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

    private string Archive => Path.Combine(_folder, _name + ".jsa");

    private string ClassList => Path.Combine(_folder, _name + ".lst");

    // The list of a run that hasn't ended, or that ended badly, may stop at any class.
    private string OpenClassList => ClassList + ".part";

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

    /// <summary>What the JVM takes to use the archive or, while there is none, to list what goes in it.</summary>
    public IEnumerable<string> Arguments()
    {
        // What the JVM says of these files would go to stdout, which carries only the bridge's messages.
        yield return "-Xlog:disable";
        yield return "-Xlog:all=error:stderr";
        if (File.Exists(Archive)) yield return $"-XX:SharedArchiveFile={Archive}";
        else if (!File.Exists(ClassList)) yield return $"-XX:DumpLoadedClassList={OpenClassList}";
    }

    /// <summary>
    /// Starts making the archive, if there is none, in a process that outlives the app. Call it after a run that ended well.
    /// </summary>
    public void MakeInBackground() => TryTo(() =>
    {
        if (!KeepClassList()) return;
        // A new process takes the priority of the one that starts it. Lowering its own later could miss the JVM under it.
        using var app = Process.GetCurrentProcess();
        var priority = app.PriorityClass;
        app.PriorityClass = ProcessPriorityClass.BelowNormal;
        try
        {
            Process.Start(MakeCommand())?.Dispose();
        }
        finally
        {
            app.PriorityClass = priority;
        }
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

    /// <summary>
    /// The command that makes the archive and only then gives it its name, so one cut short is never used. It holds the lock
    /// file open meanwhile, which ends a second one at once: the app may close again before the first is done. What went wrong
    /// is in the log file beside it.
    /// </summary>

    internal ProcessStartInfo MakeCommand()
    {
        var java = $"\"{_runtime.JavaExecutable}\" -Xshare:dump -Xlog:disable -Xlog:all=error:stderr "
            + $"-XX:SharedClassListFile={_name}.lst "
            + $"-XX:SharedArchiveFile={_name}.new @{Path.GetFileName(_argumentFile)}";
        // The names have no folder, whose characters could mean something to cmd: it runs in the folder they are in.
        return new ProcessStartInfo("cmd.exe")
        {
            Arguments = $"/d /s /c \"9>{_name}.lock (del /f /q {_name}.new 2>nul & {java} && move /y {_name}.new {_name}.jsa) >{_name}.log 2>&1\"",
            WorkingDirectory = _folder,
            UseShellExecute = false,
            CreateNoWindow = true,
        };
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
