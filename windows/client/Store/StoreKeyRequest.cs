namespace BiblePlanner.Client.Store;

/// <summary>What the shared code asks the Microsoft Store's key with. The answer repeats its id.</summary>
public sealed record StoreKeyRequest(int Id, string Ticket);
