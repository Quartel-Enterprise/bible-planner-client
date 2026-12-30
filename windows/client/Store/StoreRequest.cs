namespace BiblePlanner.Client.Store;

/// <summary>What the shared code asks the Microsoft Store. The answer repeats its id.</summary>
/// <param name="Ticket">What the server lets the app ask for the key with.</param>
public sealed record StoreRequest(string Type, int Id, string? Ticket = null)
{
    public const string Key = "key";
    public const string Review = "review";
    public const string CheckForUpdate = "checkForUpdate";
    public const string Update = "update";

    /// <summary>The only one with no answer, since the install ends the process that would hear it.</summary>
    public const string Install = "install";
}
