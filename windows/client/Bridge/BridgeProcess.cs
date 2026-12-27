using System.Diagnostics;
using System.Text;

namespace BiblePlanner.Client.Bridge;

/// <summary>Runs the shared code in a JVM process that ends with the app: closing its stdin is what stops it.</summary>
public sealed class BridgeProcess : IBridgeTransport
{
    // Longer than all the waits for the last saves at the end of the bridge's Main.kt together.
    private static readonly TimeSpan ExitTimeout = TimeSpan.FromSeconds(35);
    private readonly Process _process;

    private BridgeProcess(Process process) => _process = process;

    /// <param name="runtime">The java and the jars to run.</param>
    /// <param name="logFile">Where the process's own log goes; it starts over on every run.</param>
    public static BridgeProcess Start(BridgeRuntime runtime, string logFile)
    {
        Directory.CreateDirectory(Path.GetDirectoryName(logFile)!);
        // The classpath may pass the 32,767 characters Windows takes in a command line, so java reads it from a file.
        var argumentFile = Path.ChangeExtension(logFile, ".args");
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
        start.ArgumentList.Add("-Djava.awt.headless=true");
        if (runtime.AppCheckDebugFile is { } debugFile)
        {
            start.ArgumentList.Add($"-Dbibleplanner.appCheckDebug={debugFile}");
            // Only a development build has that file, and what is bought in one is never charged.
            start.ArgumentList.Add("-Dbibleplanner.debug=true");
        }
        start.ArgumentList.Add("@" + argumentFile);
        start.ArgumentList.Add("com.quare.bibleplanner.windows.bridge.MainKt");
        var process = Process.Start(start) ?? throw new InvalidOperationException("The JVM didn't start");
        _ = CopyLogAsync(process.StandardError, logFile);
        return new BridgeProcess(process);
    }

    public Task<string?> ReadLineAsync() => _process.StandardOutput.ReadLineAsync();

    public async Task WriteLineAsync(string line)
    {
        await _process.StandardInput.WriteAsync(line + "\n");
        await _process.StandardInput.FlushAsync();
    }

    public async ValueTask DisposeAsync()
    {
        try
        {
            _process.StandardInput.Close();
            // It saves what the screens showed before it goes; only one that hangs is ended by force.
            using var timeout = new CancellationTokenSource(ExitTimeout);
            await _process.WaitForExitAsync(timeout.Token);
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
