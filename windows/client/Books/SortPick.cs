namespace BiblePlanner.Client.Books;

/// <summary>What to tell the shared code when an order is picked in the menu of a list.</summary>
public static class SortPick
{
    /// <summary>
    /// The shared code only knows the orders by name, and goes back to the Bible's when the one in use is picked again.
    /// </summary>
    /// <param name="wanted">Null for the Bible's own order, as <paramref name="inUse"/>.</param>
    /// <returns>Null when the order wanted is already in use.</returns>
    public static NameSortOrder? Of(NameSortOrder? wanted, NameSortOrder? inUse) => wanted == inUse ? null : wanted ?? inUse;
}
