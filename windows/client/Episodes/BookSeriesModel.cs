using BiblePlanner.Client.App;

namespace BiblePlanner.Client.Episodes;

/// <summary>The series of a book's page: draws nothing, only turns the shared state into what the card binds to.</summary>
public sealed class BookSeriesModel(Func<object, Task> send) : Observable
{
    private BookSeriesState? _state;
    private AppTexts? _texts;
    private bool _isShown;
    private bool _canOpen;
    private bool _isStarting;
    private string _title = "";
    private string _details = "";
    private string _continueText = "";
    private string? _imageUrl;
    private string _coverBook = "";
    private double _progress;

    public bool IsShown { get => _isShown; private set => Set(ref _isShown, value); }

    /// <summary>Not for a series still to come.</summary>
    public bool CanOpen { get => _canOpen; private set => Set(ref _canOpen, value); }

    /// <summary>While the episode asked for is on its way.</summary>
    public bool IsStarting { get => _isStarting; private set => Set(ref _isStarting, value); }

    public string Title { get => _title; private set => Set(ref _title, value); }
    public string Details { get => _details; private set => Set(ref _details, value); }

    /// <summary>What the button that plays says; empty with nothing to play.</summary>
    public string ContinueText { get => _continueText; private set => Set(ref _continueText, value); }

    public string? ImageUrl { get => _imageUrl; private set => Set(ref _imageUrl, value); }

    /// <summary>The book whose animated cover goes over the picture, or empty where only the picture shows.</summary>
    public string CoverBook { get => _coverBook; private set => Set(ref _coverBook, value); }

    /// <summary>From 0 to 100.</summary>
    public double Progress { get => _progress; private set => Set(ref _progress, value); }

    public string OpenName => Details == "" ? Title : $"{Title}, {Details}";

    public void UpdateTexts(AppTexts texts)
    {
        _texts = texts;
        Draw();
    }

    public void Update(BookSeriesState state)
    {
        _state = state;
        Draw();
    }

    public Task OpenAsync() => send(BookSeriesEvents.Open);

    public Task ContinueAsync() => send(BookSeriesEvents.Continue);

    private void Draw()
    {
        if (_state is not { } state || _texts is not { } texts) return;
        var strings = texts.Strings;
        IsShown = state.IsVisible;
        CanOpen = state.Loaded is not null;
        IsStarting = state.Loaded?.IsStarting == true;
        ImageUrl = state.Loaded?.ImageUrl;
        CoverBook = state.Loaded is { } drawn
            ? SeriesCover.BookOf(drawn.BookId, drawn.ImageUrl, drawn.AreCoverAnimationsEnabled)
            : "";
        Progress = state.Loaded?.Percent ?? 0;
        Title = state.Loaded is { } counted
            ? strings.GetPlural("book_details_episodes_series", counted.EpisodeCount)
            : strings.Get(state.IsComingSoon ? "episode_series_coming_soon" : "windows_loading");
        Details = state.Loaded is { } series
            ? EpisodeTexts.ProgressOf(series.FinishedCount, series.EpisodeCount, series.Percent, series.IsFinished, strings)
            : state.IsComingSoon ? strings.Get("episode_series_coming_soon_body") : "";
        ContinueText = state.Loaded?.ContinueAction is { } action
            ? EpisodeTexts.ContinueOf(action.Kind, action.EpisodeNumber, strings)
            : "";
        Notify(nameof(OpenName));
    }
}
