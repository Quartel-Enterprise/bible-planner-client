using BiblePlanner.Client.Episodes;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Episodes;

/// <summary>The series of a book, on its page: opens it, or goes on with it from there.</summary>
public sealed partial class BookSeriesCard : UserControl
{
    private Func<object, Task> _send = _ => Task.CompletedTask;

    public BookSeriesCard()
    {
        Model = new BookSeriesModel(screenEvent => _send(screenEvent));
        InitializeComponent();
    }

    public BookSeriesModel Model { get; }

    public void Connect(Func<object, Task> send) => _send = send;

    private async void OnOpenClick(object sender, RoutedEventArgs e) => await Model.OpenAsync();

    private async void OnContinueClick(object sender, RoutedEventArgs e) => await Model.ContinueAsync();
}
