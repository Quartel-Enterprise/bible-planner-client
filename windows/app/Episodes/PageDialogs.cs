using BiblePlanner.App.Dialogs;

namespace BiblePlanner.App.Episodes;

/// <summary>What the pages of the episodes ask or say by themselves.</summary>
public enum PageDialog
{
    Removal,
    Celebration,
    Shortcuts,
    Downloads,
}

/// <summary>
/// The dialogs of a page that have no entry in the back stack to close them: at most one of each kind is open, and
/// each goes with the page.
/// </summary>
public sealed class PageDialogs(DialogQueue dialogs)
{
    private readonly Dictionary<PageDialog, RouteDialog> _open = [];
    // The ones the shared state still asks for, since it hasn't heard the answer.
    private readonly HashSet<PageDialog> _answered = [];

    /// <summary>Opens one the person asked for, unless it is open already.</summary>
    public void Show(PageDialog kind, Func<RouteDialog> create)
    {
        if (_open.ContainsKey(kind)) return;
        var dialog = _open[kind] = create();
        dialogs.Show(dialog);
    }

    /// <summary>Opens one the shared state asks for, or closes it for null. One answered waits for the state to say so.</summary>
    public void Follow(PageDialog kind, Func<RouteDialog>? create)
    {
        if (create is null)
        {
            _answered.Remove(kind);
            Dismiss(kind);
        }
        else if (!_answered.Contains(kind))
        {
            Show(kind, create);
        }
    }

    /// <summary>For an answer, which a dialog can't close while it is still giving.</summary>
    public async Task CloseThenAsync(PageDialog kind, Func<Task>? then = null)
    {
        await Task.Yield();
        _answered.Add(kind);
        Dismiss(kind);
        if (then is not null) await then();
    }

    public void Close()
    {
        foreach (var dialog in _open.Values) dialog.Dismiss();
        _open.Clear();
    }

    private void Dismiss(PageDialog kind)
    {
        if (_open.Remove(kind, out var dialog)) dialog.Dismiss();
    }
}
