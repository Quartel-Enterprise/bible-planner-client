namespace BiblePlanner.Client.Bridge;

/// <summary>
/// The proxy set by hand in Windows, which Java doesn't look for. One a script picks is left out: finding it may take seconds, on
/// every start and every computer.
/// </summary>
public sealed record SystemProxy(string Host, int Port, string DirectHosts = SystemProxy.ThisComputer)
{
    private const int DefaultPort = 80;
    private const string ThisComputer = "localhost|127.*|[::1]";

    /// <param name="server">Windows' <c>ProxyServer</c>: one address for all, or one for each scheme (<c>https=host:port;…</c>).</param>
    /// <param name="bypass">Windows' <c>ProxyOverride</c>: the hosts it reaches without the proxy (<c>*.example;10.*;&lt;local&gt;</c>).</param>
    public static SystemProxy? Parse(string? server, string? bypass = null)
    {
        var entries = (server ?? "").Split(';', StringSplitOptions.RemoveEmptyEntries | StringSplitOptions.TrimEntries);
        // All the app asks for is HTTPS.
        var entry = entries.FirstOrDefault(text => text.StartsWith("https=", StringComparison.OrdinalIgnoreCase))?["https=".Length..]
                    ?? entries.FirstOrDefault(text => !text.Contains('='));
        if (entry is null) return null;
        var address = entry.Contains("://", StringComparison.Ordinal) ? entry : $"http://{entry}";
        if (!Uri.TryCreate(address, UriKind.Absolute, out var uri) || uri.Scheme != Uri.UriSchemeHttp || uri.Host.Length == 0) return null;
        return new SystemProxy(uri.Host, uri.IsDefaultPort ? DefaultPort : uri.Port, DirectHostsOf(bypass));
    }

    // Java takes the same wildcards, and has no word for <local>, a name with no dot, which nothing here connects to.
    private static string DirectHostsOf(string? bypass) => string.Join('|',
        (bypass ?? "").Split(';', StringSplitOptions.RemoveEmptyEntries | StringSplitOptions.TrimEntries)
            .Where(host => !host.Contains('<'))
            .Select(host => host.Contains("://", StringComparison.Ordinal) ? host[(host.IndexOf("://", StringComparison.Ordinal) + 3)..] : host)
            .Prepend(ThisComputer));

    // The list has one name for both, http's.
    internal IEnumerable<string> Arguments() => [$"-Dhttps.proxyHost={Host}", $"-Dhttps.proxyPort={Port}", $"-Dhttp.nonProxyHosts={DirectHosts}"];
}
