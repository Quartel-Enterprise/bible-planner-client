using System.Diagnostics;
using System.Text;

namespace BiblePlanner.Client.Bridge;

/// <summary>Runs the shared code in a JVM process that ends with the app: closing its stdin is what stops it.</summary>
public sealed class BridgeProcess : IBridgeTransport
{
    // Longer than all the waits for the last saves at the end of the bridge's Main.kt together.
    private static readonly TimeSpan ExitTimeout = TimeSpan.FromSeconds(40);
    private readonly Process _process;

    private readonly ClassArchive? _classArchive;
    // Its first message says it is ready. Before it, few of the classes have loaded.
    private volatile bool _hasSpoken;

    /// <summary>
    /// Whether another version takes this one's place once it ends, which has no use for what would make this one start faster.
    /// </summary>
    public bool IsBeingReplaced { get; set; }

    private BridgeProcess(Process process, ClassArchive? classArchive)
    {
        _process = process;
        _classArchive = classArchive;
    }

    /// <param name="runtime">The java and the jars to run.</param>
    /// <param name="logFile">Where the process's own log goes; it starts over on every run.</param>
    public static BridgeProcess Start(BridgeRuntime runtime, string logFile)
    {
        Directory.CreateDirectory(Path.GetDirectoryName(logFile)!);
        // The classpath may pass the 32,767 characters Windows takes in a command line, so java reads it from a file.
        var argumentFile = ArgumentFileOf(logFile);
        File.WriteAllText(argumentFile, runtime.ClasspathArgument, new UTF8Encoding(false));
        var start = new ProcessStartInfo(runtime.JavaExecutable)
        {
            UseShellExecute = false,
            CreateNoWindow = true,
            RedirectStandardInput = true,
            RedirectStandardOutput = true,
            RedirectStandardError = true,
            StandardInputEncoding = new UTF8Encoding(false),
            StandardOutputEncoding = Encoding.UTF8,
            StandardErrorEncoding = Encoding.UTF8,
        };
        var classArchive = OpenClassArchive(runtime, Path.GetDirectoryName(logFile)!, argumentFile);
        foreach (var argument in ArgumentsFor(runtime, argumentFile, classArchive))
        {
            start.ArgumentList.Add(argument);
        }
        var process = Process.Start(start) ?? throw new InvalidOperationException("The JVM didn't start");
        _ = CopyLogAsync(process.StandardError, logFile);
        return new BridgeProcess(process, classArchive);
    }

    /// <summary>
    /// Makes what the next runs start faster with, when the app was started only for that (see <see cref="ClassArchive"/>).
    /// </summary>
    /// <returns>Whether it was, so the app has nothing else to do.</returns>
    public static bool MakesClassArchive(string[] arguments, Func<BridgeRuntime> findRuntime, string logFile)
    {
        if (arguments is not [ClassArchive.MakeArgument]) return false;
        OpenClassArchive(findRuntime(), Path.GetDirectoryName(logFile)!, ArgumentFileOf(logFile))?.Make();
        return true;
    }

    private static string ArgumentFileOf(string logFile) => Path.ChangeExtension(logFile, ".args");

    private static ClassArchive? OpenClassArchive(BridgeRuntime runtime, string folder, string argumentFile)
    {
        // A checkout's jars change with every build, so an archive of them would hardly be used.
        if (runtime.IsDevelopment) return null;
        try
        {
            return ClassArchive.Open(runtime, folder, argumentFile);
        }
        catch (Exception exception) when (exception is IOException or UnauthorizedAccessException)
        {
            // The app only starts slower without it.
            return null;
        }
    }

    internal static IEnumerable<string> ArgumentsFor(BridgeRuntime runtime, string argumentFile, ClassArchive? classArchive)
    {
        yield return "-Djava.awt.headless=true";
        if (runtime.AppCheckDebugFile is { } debugFile) yield return $"-Dbibleplanner.appCheckDebug={debugFile}";
        if (runtime.DevSignInFile is { } devSignInFile) yield return $"-Dbibleplanner.devSignIn={devSignInFile}";
        if (runtime.IsDevelopment) yield return "-Dbibleplanner.debug=true";
        // Java waits for the network through a socket file in the temporary folder. Windows moves that folder for an
        // installed app and can't connect to a socket there, so nothing would load. With no folder, Java uses TCP.
        else yield return $"-Djdk.net.unixdomain.tmpdir={Path.Combine(runtime.JarFolder, "none")}";
        foreach (var argument in classArchive?.Arguments() ?? []) yield return argument;
        yield return "@" + argumentFile;
        yield return "com.quare.bibleplanner.windows.bridge.MainKt";
    }

    public async Task<string?> ReadLineAsync()
    {
        var line = await _process.StandardOutput.ReadLineAsync().ConfigureAwait(false);
        _hasSpoken |= line is not null;
        return line;
    }

    public async Task WriteLineAsync(string line)
    {
        await _process.StandardInput.WriteAsync(line + "\n").ConfigureAwait(false);
        await _process.StandardInput.FlushAsync().ConfigureAwait(false);
    }

    public async ValueTask DisposeAsync()
    {
        try
        {
            _process.StandardInput.Close();
            // It saves what the screens showed before it goes; only one that hangs is ended by force.
            using var timeout = new CancellationTokenSource(ExitTimeout);
            await _process.WaitForExitAsync(timeout.Token);
            if (_hasSpoken && !IsBeingReplaced && _process.ExitCode == 0 && _classArchive is not null) await Task.Run(_classArchive.MakeInBackground);
        }
        catch (Exception exception) when (exception is OperationCanceledException or IOException)
        {
            if (!_process.HasExited) _process.Kill();
        }
        _process.Dispose();
    }

    // Read to its end whatever happens to the file, or a full pipe would block the process.
    private static async Task CopyLogAsync(StreamReader errors, string logFile)
    {
        StreamWriter? log = null;
        try
        {
            log = new StreamWriter(logFile, append: false) { AutoFlush = true };
        }
        catch (Exception exception) when (exception is IOException or UnauthorizedAccessException)
        {
            // A second copy of the app holds the file: this one goes on without a log.
        }
        await using (log)
        {
            while (await errors.ReadLineAsync() is { } line)
            {
                if (log is not null) await log.WriteLineAsync(line);
            }
        }
    }
}
