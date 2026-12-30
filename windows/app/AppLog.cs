using System.Diagnostics;
using System.Globalization;
using BiblePlanner.Client.App;

namespace BiblePlanner.App;

/// <summary>What went wrong in this run, beside the bridge's own log. It starts over on every run.</summary>
public static class AppLog
{
    private static readonly Lock Gate = new();
    private static readonly string File = PathOf("app.log");
    private static bool _isStarted;

    public static string PathOf(string name) => Path.Combine(
        Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),
        AppFolder.Name,
        "Logs",
        name);

    public static void Write(string message)
    {
        Debug.WriteLine(message);
        var line = $"{DateTime.Now.ToString("O", CultureInfo.InvariantCulture)} {message}{Environment.NewLine}";
        lock (Gate)
        {
            try
            {
                Directory.CreateDirectory(Path.GetDirectoryName(File)!);
                if (_isStarted) System.IO.File.AppendAllText(File, line);
                else System.IO.File.WriteAllText(File, line);
                _isStarted = true;
            }
            catch (Exception exception) when (exception is IOException or UnauthorizedAccessException)
            {
                // The app goes on without its log.
            }
        }
    }
}
