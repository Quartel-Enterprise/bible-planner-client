using BiblePlanner.Client.Bridge;

namespace BiblePlanner.Client.Covers;

/// <summary>
/// Brings one place on screen the files of its cover, from a screen of its own: together they would be too large for the
/// state of a list. A place reused for another book keeps its screen.
/// </summary>
/// <param name="onFiles">Takes the files of the cover shown now, and never those on their way for the one before.</param>
public sealed class CoverFeed(BridgeClient bridge, Action<CoverState> onFiles)
{
    private Task<BridgeScreen>? _screen;
    private (string Book, CoverKind Kind)? _shown;

    public BridgeClient Bridge { get; } = bridge;

    public async Task ShowAsync(string book, CoverKind kind)
    {
        if (_shown == (book, kind)) return;
        _shown = (book, kind);
        var screen = _screen ??= Bridge.OpenAsync<CoverState>("cover", null, Take, _ => { }, _ => TakeNone());
        var opened = await screen;
        // Reused for another cover, or let go, while it opened.
        if (_shown == (book, kind) && _screen == screen) await opened.SendAsync(CoverEvents.Show(book, kind));
    }

    public async Task CloseAsync()
    {
        var screen = _screen;
        (_screen, _shown) = (null, null);
        if (screen is not null) await (await screen).DisposeAsync();
    }

    // Its screen didn't open, which is as having no cover.
    private void TakeNone()
    {
        if (_shown is { } shown) onFiles(new CoverState(shown.Book, shown.Kind, null, null));
    }

    private void Take(CoverState files)
    {
        if (_shown is { } shown && files.Book == shown.Book && files.Kind == shown.Kind) onFiles(files);
    }
}
