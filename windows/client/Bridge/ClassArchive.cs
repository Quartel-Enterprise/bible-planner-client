using System.ComponentModel;
using System.Diagnostics;
using System.Security.Cryptography;
using System.Text;

namespace BiblePlanner.Client.Bridge;

/// <summary>
/// The bridge's classes ready to load, which makes an installed app start in half the time. It is made on the person's
/// computer, since the JVM refuses one made for jars with other dates, and Windows dates a package's files when it
/// installs them. The first run of a version only lists the classes; once it ends, a process of its own makes the file,
/// which takes half a minute. Asking the JVM for it in the run itself would hold the first window for 20 seconds.
/// </summary>
internal sealed class ClassArchive
{
    // A computer where the file can't be made stops trying, instead of working for nothing every time the app closes.
    private static readonly TimeSpan TryingTime = TimeSpan.FromDays(7);
    /// <summary>What the app is started with to make the archive and end.</summary>
    public const string MakeArgument = "--make-class-archive";

    private readonly BridgeRuntime _runtime;
    private readonly string _folder;
    private readonly string _argumentFile;
    private readonly string _name;

    private ClassArchive(BridgeRuntime runtime, string folder, string argumentFile)
    {
        _runtime = runtime;
        _folder = folder;
        _argumentFile = argumentFile;
        _name = $"classes-{VersionOf(runtime)}";
    }

    private string Archive => PathOf(".jsa");

    private string ClassList => PathOf(".lst");

    // The list of a run that hasn't ended, or that ended badly, may stop at any class.
    private string OpenClassList => ClassList + ".part";

    private string PathOf(string extension) => Path.Combine(_folder, _name + extension);

    /// <summary>The archive of this version of the app, with the files of the other ones deleted.</summary>
    /// <param name="runtime">The java and the jars it is for.</param>
    /// <param name="folder">Where its files are.</param>
    /// <param name="argumentFile">The file with the classpath, which has to be the same in every run.</param>
    public static ClassArchive Open(BridgeRuntime runtime, string folder, string argumentFile)
    {
        var archive = new ClassArchive(runtime, folder, argumentFile);
        foreach (var file in Directory.GetFiles(folder, "classes-*"))
        {
            if (!Path.GetFileName(file).StartsWith(archive._name + ".", StringComparison.Ordinal)) TryTo(() => Delete(file));
        }
        return archive;
    }

    /// <summary>
    /// What the JVM takes to use the archive or, while there is none, to list what goes in it. It runs in their folder
    /// (<see cref="BridgeProcess.Start"/>).
    /// </summary>
    public IEnumerable<string> Arguments()
    {
        // What the JVM says of these files would go to stdout, which carries only the bridge's messages.
        yield return "-Xlog:disable";
        yield return "-Xlog:all=error:stderr";
        if (File.Exists(Archive)) yield return $"-XX:SharedArchiveFile={Path.GetFileName(Archive)}";
        else if (!File.Exists(ClassList)) yield return $"-XX:DumpLoadedClassList={Path.GetFileName(OpenClassList)}";
    }

    /// <summary>
    /// Starts making the archive, if there is none, in a process that outlives the app. Call it after a run that ended well.
    /// </summary>
    public void MakeInBackground() => TryTo(() =>
    {
        // The app itself, with no window: Windows lets no program from outside an installed app, as cmd, start its java.
        if (KeepClassList()) Process.Start(Environment.ProcessPath!, [MakeArgument])?.Dispose();
    });

    /// <summary>
    /// Makes the archive and only then gives it its name, so one cut short is never used. It holds the lock file open
    /// meanwhile, which ends a second one at once: the app may close again before the first is done. What went wrong is in the
    /// log file beside it.
    /// </summary>
    public void Make() => TryTo(() =>
    {
        using var held = new FileStream(PathOf(".lock"), FileMode.Create, FileAccess.Write, FileShare.None);
        if (File.Exists(Archive) || !File.Exists(ClassList)) return;
        var unfinished = PathOf(".new");
        Delete(unfinished);
        // The JVM takes the priority of the process that starts it.
        using (var self = Process.GetCurrentProcess()) self.PriorityClass = ProcessPriorityClass.BelowNormal;
        var start = new ProcessStartInfo(_runtime.JavaExecutable)
        {
            UseShellExecute = false,
            CreateNoWindow = true,
            RedirectStandardError = true,
            WorkingDirectory = _folder,
        };
        string[] arguments =
        [
            "-Xshare:dump", "-Xlog:disable", "-Xlog:all=error:stderr",
            $"-XX:SharedClassListFile={Path.GetFileName(ClassList)}",
            $"-XX:SharedArchiveFile={Path.GetFileName(unfinished)}", "@" + Path.GetFileName(_argumentFile),
        ];
        foreach (var argument in arguments) start.ArgumentList.Add(argument);
        using var java = Process.Start(start)!;
        File.WriteAllText(PathOf(".log"), java.StandardError.ReadToEnd());
        java.WaitForExit();
        if (java.ExitCode == 0) File.Move(unfinished, Archive);
    });

    /// <summary>Takes the list of the run that ended as whole, and tells whether to make the archive of it.</summary>
    internal bool KeepClassList()
    {
        if (File.Exists(Archive)) return false;
        if (File.Exists(OpenClassList))
        {
            File.Move(OpenClassList, ClassList, overwrite: true);
            // The JVM writes it as classes load, which may have stopped days before a long run ended.
            File.SetLastWriteTimeUtc(ClassList, DateTime.UtcNow);
        }
        return File.Exists(ClassList) && DateTime.UtcNow - File.GetLastWriteTimeUtc(ClassList) < TryingTime;
    }

    // The JVM checks the same: an update, which changes the jars, has an archive of its own.
    private static string VersionOf(BridgeRuntime runtime)
    {
        var files = Directory.GetFiles(runtime.JarFolder, "*.jar").Order(StringComparer.Ordinal).Append(runtime.JavaExecutable);
        var version = new StringBuilder();
        foreach (var file in files.Select(path => new FileInfo(path)))
        {
            version.Append(file.FullName).Append('|').Append(file.Length).Append('|').Append(file.LastWriteTimeUtc.Ticks).Append('\n');
        }
        return Convert.ToHexStringLower(SHA256.HashData(Encoding.UTF8.GetBytes(version.ToString())))[..16];
    }

    // The JVM makes the archive read-only, which Windows doesn't delete.
    private static void Delete(string file)
    {
        if (!File.Exists(file)) return;
        File.SetAttributes(file, FileAttributes.Normal);
        File.Delete(file);
    }

    private static void TryTo(Action action)
    {
        try
        {
            action();
        }
        catch (Exception exception) when (exception is IOException or UnauthorizedAccessException
            or InvalidOperationException or Win32Exception)
        {
            // The app only starts slower without it.
        }
    }
}
