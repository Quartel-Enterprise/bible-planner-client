namespace BiblePlanner.Client.Bridge;

/// <summary>
/// The proxy set by hand in Windows, which Java doesn't look for. One a script picks is left out: finding it may take seconds, on
/// every start and every computer.
/// </summary>
public sealed record SystemProxy(string Host, int Port)
{
    private const int DefaultPort = 80;

    /// <param name="server">Windows' <c>ProxyServer</c>: one address for all, or one for each scheme (<c>https=host:port;…</c>).</param>
    public static SystemProxy? Parse(string? server)
    {
        var entries = (server ?? "").Split(';', StringSplitOptions.RemoveEmptyEntries | StringSplitOptions.TrimEntries);
        // All the app asks for is HTTPS.
        var entry = entries.FirstOrDefault(text => text.StartsWith("https=", StringComparison.OrdinalIgnoreCase))?["https=".Length..]
                    ?? entries.FirstOrDefault(text => !text.Contains('='));
        if (entry is null) return null;
        var address = entry.Contains("://", StringComparison.Ordinal) ? entry : $"http://{entry}";
        if (!Uri.TryCreate(address, UriKind.Absolute, out var uri) || uri.Scheme != Uri.UriSchemeHttp || uri.Host.Length == 0) return null;
        return new SystemProxy(uri.Host, uri.IsDefaultPort ? DefaultPort : uri.Port);
    }

    internal IEnumerable<string> Arguments() => [$"-Dhttps.proxyHost={Host}", $"-Dhttps.proxyPort={Port}"];
}
