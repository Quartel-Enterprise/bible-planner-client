using BiblePlanner.App.Covers;
using BiblePlanner.App.Dialogs;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Episodes;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Episodes;

/// <summary>A series: how much of it was heard and its episodes, each to play, download or mark.</summary>
public sealed partial class SeriesPage : UserControl, IRoutePage, ICoverHost
{
    private readonly PageDialogs _own;
    private readonly Action<AppNotice> _showNotice;
    private AppTexts _texts;
    private DownloadsDialog? _downloads;

    public SeriesPage(Func<object, Task> send, DialogQueue dialogs, Action<AppNotice> showNotice, AppTexts texts)
    {
        (_own, _showNotice, _texts) = (new PageDialogs(dialogs), showNotice, texts);
        Model = new SeriesPageModel(send);
        Covers = new CoverStage(this);
        InitializeComponent();
        ApplyTexts(texts);
        Failure.RetryClicked += async () => await Model.RetryAsync();
        ConnectionView.RetryRequested += async () => await Model.RetryAsync();
        Model.PropertyChanged += (_, change) =>
        {
            if (change.PropertyName == nameof(Model.CelebratedCount)) Celebrate();
            if (change.PropertyName == nameof(Model.Downloads)) _downloads?.Update();
            // Behind a failure it would keep its files, and go on moving.
            if (change.PropertyName == nameof(Model.IsLoaded)) Covers.CanMove = Model.IsLoaded;
        };
        // Finished while another page was over it, it waits for this one to be back in view.
        RegisterPropertyChangedCallback(VisibilityProperty, (_, _) => Celebrate());
    }

    public SeriesPageModel Model { get; }

    /// <summary>They may move while the page shows its content: the model already leaves out the ones that may not.</summary>
    public CoverStage Covers { get; }

    public void ApplyTexts(AppTexts texts)
    {
        _texts = texts;
        AutomationProperties.SetName(LoadingRing, texts.Strings.Get("windows_loading"));
        Failure.RetryText = texts.Strings.Get("episodes_retry");
        Labels.Set(DownloadsButton, texts.Strings.Get("episodes_downloads"));
        Model.UpdateTexts(texts);
    }

    public void Handle(EpisodeNotice notice) => _showNotice(notice.ToNotice(_texts.Strings));

    public void Leave()
    {
        _downloads = null;
        _own.Close();
    }

    public Task GoBackAsync() => Model.GoBackAsync();

    private void Celebrate() => _own.Follow(PageDialog.Celebration, Visibility == Visibility.Visible && Model.CelebratedCount is { } count
        ? () => SeriesDialogs.CreateCelebration(
            Model.Title,
            count,
            _texts.Strings,
            () => _own.CloseThenAsync(PageDialog.Celebration, () => Model.FinishCelebrationAsync(count)))
        : null);

    private void OnSizeChanged(object sender, SizeChangedEventArgs e) => Cover.Fit(e.NewSize.Width, widest: 240);

    private async void OnContinueClick(object sender, RoutedEventArgs e) => await Model.ContinueAsync();

    private async void OnDownloadsClick(object sender, RoutedEventArgs e)
    {
        ShowDownloads();
        await Model.ReportDownloadsOpenedAsync();
    }

    private void ShowDownloads() => _own.Show(PageDialog.Downloads, () => _downloads = new DownloadsDialog(
        Model,
        _texts.Strings,
        () => CloseDownloadsThenAsync(AskToRemoveAll),
        () => CloseDownloadsThenAsync()));

    // A closed list is drawn no more.
    private Task CloseDownloadsThenAsync(Func<Task>? then = null)
    {
        _downloads = null;
        return _own.CloseThenAsync(PageDialog.Downloads, then);
    }

    private Task AskToRemoveAll()
    {
        var strings = _texts.Strings;
        _own.Show(PageDialog.Removal, () => new QuestionDialog(
            strings.Get("episodes_downloads_remove_all_title"),
            strings.Get("episodes_downloads_remove_all_message"),
            strings.Get("episodes_download_remove"),
            strings.Get("episodes_download_keep"),
            () => _own.CloseThenAsync(PageDialog.Removal, Model.DeleteAllDownloadsAsync),
            () => _own.CloseThenAsync(PageDialog.Removal, BackToDownloads)));
        return Task.CompletedTask;

        // Two dialogs can't be open at once, so the list that asked is opened again.
        Task BackToDownloads()
        {
            ShowDownloads();
            return Task.CompletedTask;
        }
    }

    private async void OnEpisodeOpened(EpisodeModel episode) => await Model.OpenEpisodeAsync(episode);

    private async void OnFinishedToggled(EpisodeModel episode) => await Model.ToggleFinishedAsync(episode);

    private async void OnDownloadToggled(EpisodeModel episode)
    {
        if (!await Model.ToggleDownloadAsync(episode)) return;
        _own.Show(PageDialog.Removal, () => SeriesDialogs.CreateRemoval(
            episode.Number,
            _texts.Strings,
            () => _own.CloseThenAsync(PageDialog.Removal, () => Model.DeleteDownloadAsync(episode)),
            () => _own.CloseThenAsync(PageDialog.Removal)));
    }
}
