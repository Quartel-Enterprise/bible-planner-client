using System.Diagnostics;
using System.Text;

namespace BiblePlanner.Client.Bridge;

/// <summary>Runs the shared code in a JVM process that ends with the app: closing its stdin is what stops it.</summary>
public sealed class BridgeProcess : IBridgeTransport
{
    // Longer than all the waits for the last saves at the end of the bridge's Main.kt together.
    private static readonly TimeSpan ExitTimeout = TimeSpan.FromSeconds(40);
    // Far more than a run writes, unless something fails over and over.
    private const long LogLimit = 5_000_000;
    private readonly Process _process;

    private readonly ClassArchive? _classArchive;
    // Its first message says it is ready. Before it, few of the classes have loaded.
    private volatile bool _hasSpoken;

    /// <summary>
    /// Whether its end leaves out making what the next runs start faster with: another version takes its place, or it opened no
    /// window, and so loaded few of the classes.
    /// </summary>
    public bool SkipsClassArchive { get; set; }

    private BridgeProcess(Process process, ClassArchive? classArchive)
    {
        _process = process;
        _classArchive = classArchive;
    }

    /// <param name="runtime">The java and the jars to run.</param>
    /// <param name="logFile">Where the process's own log goes; it starts over on every run.</param>
    /// <param name="proxy">The proxy Windows is set to, or null.</param>
    public static BridgeProcess Start(BridgeRuntime runtime, string logFile, SystemProxy? proxy = null)
    {
        var folder = Path.GetDirectoryName(logFile)!;
        Directory.CreateDirectory(folder);
        // The classpath may pass the 32,767 characters Windows takes in a command line, so java reads it from a file.
        var argumentFile = ArgumentFileOf(logFile);
        File.WriteAllText(argumentFile, runtime.ClasspathArgument, new UTF8Encoding(false));
        var start = new ProcessStartInfo(runtime.JavaExecutable)
        {
            // Java reads its command line in the computer's old code page, which may lack letters of the person's name and so of
            // this folder's. From inside it, its files need only their names.
            WorkingDirectory = folder,
            UseShellExecute = false,
            CreateNoWindow = true,
            RedirectStandardInput = true,
            RedirectStandardOutput = true,
            RedirectStandardError = true,
            StandardInputEncoding = new UTF8Encoding(false),
            StandardOutputEncoding = Encoding.UTF8,
            StandardErrorEncoding = Encoding.UTF8,
        };
        var classArchive = OpenClassArchive(runtime, folder, argumentFile);
        foreach (var argument in ArgumentsFor(runtime, argumentFile, classArchive, proxy))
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

    internal static IEnumerable<string> ArgumentsFor(
        BridgeRuntime runtime, string argumentFile, ClassArchive? classArchive, SystemProxy? proxy = null)
    {
        yield return "-Djava.awt.headless=true";
        if (runtime.AppCheckDebugFile is { } debugFile) yield return $"-Dbibleplanner.appCheckDebug={debugFile}";
        if (runtime.DevSignInFile is { } devSignInFile) yield return $"-Dbibleplanner.devSignIn={devSignInFile}";
        if (runtime.IsDevelopment) yield return "-Dbibleplanner.debug=true";
        // Java waits for the network through a socket file in the temporary folder. Windows moves that folder for an
        // installed app and can't connect to a socket there, so nothing would load. With no folder, Java uses TCP.
        else yield return $"-Djdk.net.unixdomain.tmpdir={Path.Combine(runtime.JarFolder, "none")}";
        // Beside the jars, or the library would leave a copy of it in the temporary folder on every start.
        yield return $"-Dandroidx.sqlite.driver.bundled.path={runtime.JarFolder}";
        foreach (var argument in proxy?.Arguments() ?? []) yield return argument;
        foreach (var argument in classArchive?.Arguments() ?? []) yield return argument;
        yield return "@" + Path.GetFileName(argumentFile);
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
            if (_hasSpoken && !SkipsClassArchive && _process.ExitCode == 0 && _classArchive is not null) await Task.Run(_classArchive.MakeInBackground);
        }
        // The last one is a write that never ended, to a process that reads no more.
        catch (Exception exception) when (exception is OperationCanceledException or IOException or InvalidOperationException)
        {
            if (!_process.HasExited) _process.Kill();
        }
        _process.Dispose();
    }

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
        await CopyLogAsync(errors, log);
    }

    // Read to its end whatever happens to the file, as on a full disk, or a full pipe would block the process.
    internal static async Task CopyLogAsync(TextReader errors, TextWriter? log, long limit = LogLimit)
    {
        var length = 0L;
        while (await errors.ReadLineAsync().ConfigureAwait(false) is { } line)
        {
            if (log is null) continue;
            length += line.Length;
            try
            {
                if (length <= limit)
                {
                    await log.WriteLineAsync(line).ConfigureAwait(false);
                    continue;
                }
                await log.WriteLineAsync("The log stops here: it is too long").ConfigureAwait(false);
            }
            catch (IOException)
            {
                // The process matters more than its log.
            }
            Close(log);
            log = null;
        }
        Close(log);
    }

    private static void Close(TextWriter? log)
    {
        try
        {
            log?.Dispose();
        }
        catch (IOException)
        {
            // What it still held has nowhere to go.
        }
    }
}
