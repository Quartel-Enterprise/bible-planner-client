using System.Collections.ObjectModel;

namespace BiblePlanner.Client.ReadingPlan;

internal static class CollectionExtensions
{
    /// <summary>
    /// Makes the items the ones of these keys, in this order. An item that stays keeps its object, so the list on screen
    /// keeps its scroll position and focus.
    /// </summary>
    public static void Match<T, TKey>(
        this ObservableCollection<T> items,
        IReadOnlyList<TKey> keys,
        Func<T, TKey> keyOf,
        Func<TKey, T> create)
        where TKey : notnull
    {
        for (var i = items.Count - 1; i >= 0; i--)
        {
            if (!keys.Contains(keyOf(items[i]))) items.RemoveAt(i);
        }
        for (var i = 0; i < keys.Count; i++)
        {
            var current = i;
            while (current < items.Count && !keyOf(items[current]).Equals(keys[i])) current++;
            if (current == items.Count) items.Insert(i, create(keys[i]));
            else if (current != i) items.Move(current, i);
        }
    }
}
