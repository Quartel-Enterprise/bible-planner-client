using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App;

/// <summary>Shows one of the icons that Windows' own font doesn't have.</summary>
public sealed partial class DrawnIcon : UserControl
{
    public DrawnIcon() => InitializeComponent();

    public Drawing Drawing { get; set; }
}
