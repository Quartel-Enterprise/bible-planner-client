namespace BiblePlanner.Client.Episodes;

/// <summary>Whether two frames have the same words over the picture, which then stay as they were drawn.</summary>
public static class StageElements
{
    public static bool AreSame(StageElementState first, StageElementState second) =>
        (first.Kind, first.Kicker, first.Text, first.Reference) == (second.Kind, second.Kicker, second.Text, second.Reference)
        && first.HighlightedColumns.SequenceEqual(second.HighlightedColumns)
        && first.Items.SequenceEqual(second.Items)
        && first.Rows.Count == second.Rows.Count
        && first.Rows.Zip(second.Rows).All(rows =>
            rows.First.Label == rows.Second.Label && rows.First.Cells.SequenceEqual(rows.Second.Cells));
}
