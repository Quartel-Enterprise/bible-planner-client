using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Covers;

/// <summary>Holds covers that aren't in a page, as in a dialog, which Windows draws outside of what it was opened from.</summary>
public sealed partial class CoverFrame : Grid, ICoverHost
{
    public CoverFrame() => Covers = new CoverStage(this);

    public CoverStage Covers { get; }
}
