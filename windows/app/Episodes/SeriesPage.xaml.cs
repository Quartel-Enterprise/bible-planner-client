using BiblePlanner.App.Dialogs;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Episodes;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Episodes;

/// <summary>A series: how much of it was heard and its episodes, each to play, download or mark.</summary>
public sealed partial class SeriesPage : UserControl, IRoutePage
{
    private readonly PageDialogs _own;
    private readonly Action<string> _showNotice;
    private AppTexts _texts;

    public SeriesPage(Func<object, Task> send, DialogQueue dialogs, Action<string> showNotice, AppTexts texts)
    {
        (_own, _showNotice, _texts) = (new PageDialogs(dialogs), showNotice, texts);
        Model = new SeriesPageModel(send);
        InitializeComponent();
        ApplyTexts(texts);
        Failure.RetryClicked += async () => await Model.RetryAsync();
        Model.PropertyChanged += (_, change) =>
        {
            if (change.PropertyName == nameof(Model.CelebratedCount)) Celebrate();
        };
        // Finished while another page was over it, it waits for this one to be back in view.
        RegisterPropertyChangedCallback(VisibilityProperty, (_, _) => Celebrate());
    }

    public SeriesPageModel Model { get; }

    public void ApplyTexts(AppTexts texts)
    {
        _texts = texts;
        AutomationProperties.SetName(LoadingRing, texts.Strings.Get("windows_loading"));
        Failure.RetryText = texts.Strings.Get("episodes_retry");
        Model.UpdateTexts(texts);
    }

    public void Handle(EpisodeNotice notice) => _showNotice(notice.TextOf(_texts.Strings));

    public void Leave() => _own.Close();

    public Task GoBackAsync() => Model.GoBackAsync();

    private void Celebrate() => _own.Set(PageDialog.Celebration, Visibility == Visibility.Visible && Model.CelebratedCount is { } count
        ? () => SeriesDialogs.CreateCelebration(
            Model.Title,
            count,
            _texts.Strings,
            () => _own.CloseThenAsync(PageDialog.Celebration, () => Model.FinishCelebrationAsync(count)))
        : null);

    private void OnSizeChanged(object sender, SizeChangedEventArgs e) => Cover.Fit(e.NewSize.Width, widest: 240);

    private async void OnContinueClick(object sender, RoutedEventArgs e) => await Model.ContinueAsync();

    private async void OnEpisodeOpened(EpisodeModel episode) => await Model.OpenEpisodeAsync(episode);

    private async void OnFinishedToggled(EpisodeModel episode) => await Model.ToggleFinishedAsync(episode);

    private async void OnDownloadToggled(EpisodeModel episode)
    {
        if (!await Model.ToggleDownloadAsync(episode)) return;
        _own.Set(PageDialog.Removal, () => SeriesDialogs.CreateRemoval(
            episode.Number,
            _texts.Strings,
            () => _own.CloseThenAsync(PageDialog.Removal, () => Model.DeleteDownloadAsync(episode)),
            () => _own.CloseThenAsync(PageDialog.Removal, () => Task.CompletedTask)));
    }
}
