namespace BiblePlanner.Client.Books;

/// <summary>What to tell the shared code when an order is picked in the menu of a list.</summary>
/// <remarks>The shared code only knows the orders by name, and goes back to the Bible's when the one in use is picked again.</remarks>
public sealed class SortPick
{
    // With what was picked and the shared code hasn't answered yet, or a second pick would be told from the order before it.
    private NameSortOrder? _inUse;

    /// <param name="inUse">Null for the Bible's own order.</param>
    public void Sync(NameSortOrder? inUse) => _inUse = inUse;

    /// <param name="wanted">Null for the Bible's own order.</param>
    /// <returns>Null when the order wanted is already in use.</returns>
    public NameSortOrder? Pick(NameSortOrder? wanted)
    {
        if (wanted == _inUse) return null;
        var pick = wanted ?? _inUse;
        _inUse = wanted;
        return pick;
    }
}
