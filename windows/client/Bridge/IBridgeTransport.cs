namespace BiblePlanner.Client.Bridge;

/// <summary>Lines of JSON to and from the process that runs the shared code.</summary>
public interface IBridgeTransport : IAsyncDisposable
{
    /// <summary>The next line, or null once the process is gone.</summary>
    Task<string?> ReadLineAsync();

    Task WriteLineAsync(string line);
}
