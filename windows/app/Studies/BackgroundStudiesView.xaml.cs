using BiblePlanner.Client.Studies;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Studies;

/// <summary>What goes on with the studies whose page was left, over the end of whichever page is in view.</summary>
public sealed partial class BackgroundStudiesView : UserControl
{
    public BackgroundStudiesView() => InitializeComponent();

    public BackgroundStudiesModel Model { get; } = new();

    private async void OnOpenClick(object sender, RoutedEventArgs e) =>
        await Model.OpenAsync((BackgroundStudyModel)((Button)sender).Tag);

    private async void OnDismissClick(object sender, RoutedEventArgs e) =>
        await Model.DismissAsync((BackgroundStudyModel)((Button)sender).Tag);
}
