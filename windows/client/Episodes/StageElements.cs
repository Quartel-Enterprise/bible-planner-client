namespace BiblePlanner.Client.Episodes;

/// <summary>Whether two frames have the same over the picture, which then stays as it was drawn.</summary>
public static class StageElements
{
    public static bool AreSame(IReadOnlyList<StageElementState> first, IReadOnlyList<StageElementState> second) =>
        first.Count == second.Count && first.Zip(second).All(pair => AreSame(pair.First, pair.Second));

    private static bool AreSame(StageElementState first, StageElementState second) =>
        (first.Kind, first.Kicker, first.Text, first.Reference) == (second.Kind, second.Kicker, second.Text, second.Reference)
        && first.HighlightedColumns.SequenceEqual(second.HighlightedColumns)
        && first.Items.SequenceEqual(second.Items)
        && first.Rows.Count == second.Rows.Count
        && first.Rows.Zip(second.Rows).All(rows =>
            rows.First.Label == rows.Second.Label && rows.First.Cells.SequenceEqual(rows.Second.Cells));
}
