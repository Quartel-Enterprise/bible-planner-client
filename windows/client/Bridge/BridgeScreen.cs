namespace BiblePlanner.Client.Bridge;

/// <summary>An open screen of the shared code. Disposing it clears its ViewModel.</summary>
public sealed class BridgeScreen(int id, BridgeClient client) : IAsyncDisposable
{
    public Task SendAsync(object screenEvent) => client.SendAsync(id, screenEvent);

    public async ValueTask DisposeAsync() => await client.CloseAsync(id);
}
