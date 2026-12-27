using Windows.ApplicationModel.DataTransfer;

namespace BiblePlanner.App;

/// <summary>Puts a text in the clipboard.</summary>
internal static class Copying
{
    /// <summary>Whether it was copied: another program may hold the clipboard.</summary>
    public static bool TryCopy(string text)
    {
        var content = new DataPackage();
        content.SetText(text);
        try
        {
            Clipboard.SetContent(content);
        }
        catch (Exception exception)
        {
            AppLog.Write($"The text wasn't copied: {exception}");
            return false;
        }
        try
        {
            // So it can still be pasted once the app closed.
            Clipboard.Flush();
        }
        catch (Exception exception)
        {
            AppLog.Write($"The copied text goes with the app: {exception}");
        }
        return true;
    }
}
