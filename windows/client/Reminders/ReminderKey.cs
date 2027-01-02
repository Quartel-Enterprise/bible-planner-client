using System.Security.Cryptography;
using BiblePlanner.Client.App;

namespace BiblePlanner.Client.Reminders;

/// <summary>
/// What tells a button of this app's notifications from an address a page made up, which Windows opens the app with all
/// the same. It is made once, beside the rest of the app's data, since a notification outlives the run that planned it.
/// </summary>
public static class ReminderKey
{
    private const string FileName = "reminder-key.txt";
    private const int ByteCount = 16;

    /// <param name="appData">The APPDATA variable, which an automated run points elsewhere.</param>
    /// <returns>Empty when it can't be kept, which no address is taken for.</returns>
    public static string In(string? appData)
    {
        if (string.IsNullOrEmpty(appData)) return "";
        var folder = Path.Combine(appData, AppFolder.Name);
        var file = Path.Combine(folder, FileName);
        try
        {
            if (File.Exists(file) && File.ReadAllText(file) is { Length: ByteCount * 2 } kept) return kept;
            Directory.CreateDirectory(folder);
            var made = Convert.ToHexStringLower(RandomNumberGenerator.GetBytes(ByteCount));
            File.WriteAllText(file, made);
            return made;
        }
        catch (Exception exception) when (exception is IOException or UnauthorizedAccessException)
        {
            return "";
        }
    }
}
