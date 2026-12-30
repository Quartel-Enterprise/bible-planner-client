namespace BiblePlanner.Client.Store;

/// <summary>What the Microsoft Store answered to a <see cref="StoreRequest"/>, by the request's id.</summary>
public static class StoreAnswers
{
    /// <param name="key">Null when the Store gave none, as to who isn't signed in to it.</param>
    public static object Key(int id, string? key) => new { type = StoreRequest.Key, id, key };

    /// <param name="wasShown">Whether the person saw the request, whatever they did with it.</param>
    public static object Review(int id, bool wasShown) => new { type = StoreRequest.Review, id, wasShown };

    /// <param name="version">Null without an update, and when the Store doesn't tell the one it has.</param>
    public static object CheckForUpdate(int id, StoreUpdateCheck result, string? version) =>
        new { type = StoreRequest.CheckForUpdate, id, result, version };

    public static object Update(int id, StoreUpdateDownload result) => new { type = StoreRequest.Update, id, result };
}
