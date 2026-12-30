using BiblePlanner.Client.Episodes;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Episodes;

/// <summary>The series of a book, on its page: opens it, or goes on with it from there.</summary>
public sealed partial class BookSeriesCard : UserControl
{
    // Under it the button leaves the series' name no room beside it.
    private const double ButtonBesideWidth = 520;

    private Func<object, Task> _send = _ => Task.CompletedTask;

    public BookSeriesCard()
    {
        Model = new BookSeriesModel(screenEvent => _send(screenEvent));
        InitializeComponent();
        SizeChanged += (_, size) => PlaceButton(size.NewSize.Width >= ButtonBesideWidth);
    }

    public BookSeriesModel Model { get; }

    public void Connect(Func<object, Task> send) => _send = send;

    private void PlaceButton(bool isBeside)
    {
        Grid.SetColumnSpan(OpenButton, isBeside ? 1 : 2);
        Grid.SetRow(ContinueButton, isBeside ? 0 : 1);
        Grid.SetColumn(ContinueButton, isBeside ? 1 : 0);
        Grid.SetColumnSpan(ContinueButton, isBeside ? 1 : 2);
        ContinueButton.Margin = isBeside ? new Thickness(0, 0, 8, 0) : new Thickness(8, 4, 8, 8);
        ContinueButton.HorizontalAlignment = isBeside ? HorizontalAlignment.Left : HorizontalAlignment.Stretch;
    }

    private async void OnOpenClick(object sender, RoutedEventArgs e) => await Model.OpenAsync();

    private async void OnContinueClick(object sender, RoutedEventArgs e) => await Model.ContinueAsync();
}
