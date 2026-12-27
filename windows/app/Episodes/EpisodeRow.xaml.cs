using BiblePlanner.Client.Episodes;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Episodes;

/// <summary>An episode: plays it, and in its series downloads it and marks it as completed.</summary>
public sealed partial class EpisodeRow : UserControl
{
    public static readonly DependencyProperty EpisodeProperty = DependencyProperty.Register(
        nameof(Episode),
        typeof(EpisodeModel),
        typeof(EpisodeRow),
        new PropertyMetadata(null));

    public EpisodeRow() => InitializeComponent();

    public event Action<EpisodeModel>? Opened;
    public event Action<EpisodeModel>? DownloadToggled;
    public event Action<EpisodeModel>? FinishedToggled;

    public EpisodeModel? Episode { get => (EpisodeModel?)GetValue(EpisodeProperty); set => SetValue(EpisodeProperty, value); }

    /// <summary>Not among what a search found, which only plays them.</summary>
    public bool HasActions { get; set; } = true;

    public static Visibility Both(bool first, bool second) => Visible.When(first && second);

    private void OnOpenClick(object sender, RoutedEventArgs e) => Tell(Opened);

    private void OnDownloadClick(object sender, RoutedEventArgs e) => Tell(DownloadToggled);

    private void OnFinishedClick(object sender, RoutedEventArgs e) => Tell(FinishedToggled);

    private void Tell(Action<EpisodeModel>? listener)
    {
        if (Episode is { } episode) listener?.Invoke(episode);
    }
}
