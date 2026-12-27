using BiblePlanner.App.Dialogs;

namespace BiblePlanner.App.Episodes;

/// <summary>What the pages of the episodes ask or say by themselves.</summary>
public enum PageDialog
{
    Removal,
    Celebration,
    Shortcuts,
}

/// <summary>
/// The dialogs of a page that have no entry in the back stack to close them: at most one of each kind is open, and
/// each goes with the page.
/// </summary>
public sealed class PageDialogs(DialogQueue dialogs)
{
    private readonly Dictionary<PageDialog, RouteDialog> _open = [];

    /// <summary>Opens one, unless it is open already, or closes it for null.</summary>
    public void Set(PageDialog kind, Func<RouteDialog>? create)
    {
        if (create is null)
        {
            if (_open.Remove(kind, out var closed)) closed.Dismiss();
            return;
        }
        if (_open.ContainsKey(kind)) return;
        var dialog = _open[kind] = create();
        dialogs.Show(dialog);
    }

    /// <summary>For an answer, which a dialog can't close while it is still giving.</summary>
    public async Task CloseThenAsync(PageDialog kind, Func<Task> then)
    {
        await Task.Yield();
        Set(kind, null);
        await then();
    }

    public void Close()
    {
        foreach (var dialog in _open.Values) dialog.Dismiss();
        _open.Clear();
    }
}
