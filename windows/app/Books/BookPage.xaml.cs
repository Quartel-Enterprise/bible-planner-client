using BiblePlanner.App.Covers;
using BiblePlanner.App.Dialogs;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Books;
using BiblePlanner.Client.Episodes;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Books;

/// <summary>A book: its reading progress, its synopsis and its chapters.</summary>
public sealed partial class BookPage : UserControl, IRoutePage, ICoverHost
{
    private readonly DialogQueue _dialogs;
    private AppTexts _texts;
    private QuestionDialog? _question;

    public BookPage(Func<object, Task> send, Func<object, Task> sendToSeries, DialogQueue dialogs, AppTexts texts)
    {
        (_dialogs, _texts) = (dialogs, texts);
        Model = new BookPageModel(send);
        Covers = new CoverStage(this);
        InitializeComponent();
        _fold = new CoverFold(Scroller, CoverPlace, WideCover, WideCoverCheck, BarGround);
        ConnectCover();
        Series.Connect(sendToSeries);
        ApplyTexts(texts);
        Model.UnmarkQuestionChanged += ShowQuestion;
        Model.PropertyChanged += (_, change) =>
        {
            if (change.PropertyName == nameof(Model.IsSynopsisExpanded)) ShowSynopsisToggle();
        };
    }

    public BookPageModel Model { get; }

    public BookSeriesModel SeriesModel => Series.Model;

    public void ApplyTexts(AppTexts texts)
    {
        _texts = texts;
        var strings = texts.Strings;
        AutomationProperties.SetName(LoadingRing, strings.Get("windows_loading"));
        foreach (var favorite in new[] { Favorite, BarFavorite, CardFavorite }) favorite.Label = strings.Get("book_details_favorite");
        Labels.Set(BackButton, strings.Get("book_details_back"));
        Labels.Set(ReplayButton, strings.Get("windows_cover_replay"));
        ProgressTitle.Text = strings.Get("book_details_reading_progress");
        foreach (var progress in new[] { BookProgress, CoverProgress }) AutomationProperties.SetName(progress, ProgressTitle.Text);
        SynopsisTitle.Text = strings.Get("book_details_synopsis");
        ChaptersTitle.Text = strings.Get("book_details_chapters");
        Series.Model.UpdateTexts(texts);
        Model.UpdateTexts(texts);
    }

    public void Leave() => ShowQuestion(null);

    public Task GoBackAsync() => Model.GoBackAsync();

    private void ShowQuestion(string? message)
    {
        _question?.Dismiss();
        _question = null;
        if (message is null) return;
        var strings = _texts.Strings;
        _question = new QuestionDialog(
            strings.Get("book_details_unmark_all_title"),
            message,
            strings.Get("book_details_unmark_all_confirm"),
            strings.Get("book_details_unmark_all_cancel"),
            Model.ConfirmUnmarkAllAsync,
            Model.DismissUnmarkAllAsync);
        _dialogs.Show(_question);
    }

    // Nothing to show more of when the whole text fits, but always a way back from the expanded one.
    private void ShowSynopsisToggle() =>
        SynopsisToggle.Visibility = Visible.When(Model.IsSynopsisExpanded || SynopsisText.IsTextTrimmed);

    private void OnSynopsisTrimmed(TextBlock sender, IsTextTrimmedChangedEventArgs args) => ShowSynopsisToggle();

    private async void OnFavoriteClick(object sender, RoutedEventArgs e) => await Model.ToggleFavoriteAsync();

    private async void OnSynopsisClick(object sender, RoutedEventArgs e) => await Model.ToggleSynopsisAsync();

    private async void OnChapterClick(object sender, RoutedEventArgs e)
    {
        if (sender is Button { Tag: ChapterModel chapter }) await Model.OpenChapterAsync(chapter);
    }

    private async void OnToggleAllClick(object sender, RoutedEventArgs e) => await Model.ToggleAllChaptersAsync();
}
