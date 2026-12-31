using BiblePlanner.App.Covers;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.CoverCheck;

internal sealed partial class CoverPage : Grid, ICoverHost
{
    public CoverPage() => Covers = new CoverStage(this);

    public CoverStage Covers { get; }
}
