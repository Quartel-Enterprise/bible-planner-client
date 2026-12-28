namespace BiblePlanner.Client.Store;

/// <param name="Id">The request's.</param>
/// <param name="Key">Null when the Store gave none, as to who isn't signed in to it.</param>
public sealed record StoreKeyAnswer(int Id, string? Key);
