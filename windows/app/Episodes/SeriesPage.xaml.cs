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
    private readonly DialogQueue _dialogs;
    private readonly Action<string> _showNotice;
    private AppTexts _texts;
    private QuestionDialog? _removal;
    private QuestionDialog? _celebration;

    public SeriesPage(Func<object, Task> send, DialogQueue dialogs, Action<string> showNotice, AppTexts texts)
    {
        (_dialogs, _showNotice, _texts) = (dialogs, showNotice, texts);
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

    public void Leave()
    {
        CloseRemoval();
        CloseCelebration();
    }

    public Task GoBackAsync() => Model.GoBackAsync();

    private void Celebrate()
    {
        if (Model.CelebratedCount is not { } count)
        {
            CloseCelebration();
            return;
        }
        if (_celebration is not null || Visibility == Visibility.Collapsed) return;
        var strings = _texts.Strings;
        _celebration = new QuestionDialog(
            strings.Get("episodes_series_completed_title", Model.Title),
            strings.GetPlural("episodes_series_completed_message", count),
            confirm: null,
            strings.Get("episodes_series_completed_ok"),
            () => Task.CompletedTask,
            async () =>
            {
                await Task.Yield();
                CloseCelebration();
                await Model.FinishCelebrationAsync(count);
            });
        _dialogs.Show(_celebration);
    }

    private void OnSizeChanged(object sender, SizeChangedEventArgs e) => Cover.Fit(e.NewSize.Width, widest: 240);

    private async void OnContinueClick(object sender, RoutedEventArgs e) => await Model.ContinueAsync();

    private async void OnEpisodeOpened(EpisodeModel episode) => await Model.OpenEpisodeAsync(episode);

    private async void OnFinishedToggled(EpisodeModel episode) => await Model.ToggleFinishedAsync(episode);

    private async void OnDownloadToggled(EpisodeModel episode)
    {
        // A second click before the first question shows would leave that one with nothing to close it.
        if (_removal is not null || !await Model.ToggleDownloadAsync(episode)) return;
        var strings = _texts.Strings;
        _removal = new QuestionDialog(
            strings.Get("episodes_download_remove_title"),
            strings.Get("episodes_download_remove_message", episode.Number),
            strings.Get("episodes_download_remove"),
            strings.Get("episodes_download_keep"),
            async () =>
            {
                await CloseAnsweredRemovalAsync();
                await Model.DeleteDownloadAsync(episode);
            },
            CloseAnsweredRemovalAsync);
        _dialogs.Show(_removal);
    }

    // The page's own dialogs have no entry in the back stack to close them, and one can't close while it is answering.
    private async Task CloseAnsweredRemovalAsync()
    {
        await Task.Yield();
        CloseRemoval();
    }

    private void CloseRemoval()
    {
        _removal?.Dismiss();
        _removal = null;
    }

    private void CloseCelebration()
    {
        _celebration?.Dismiss();
        _celebration = null;
    }
}
