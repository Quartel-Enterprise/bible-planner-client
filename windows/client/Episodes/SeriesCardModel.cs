using System.Collections.ObjectModel;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Localization;

namespace BiblePlanner.Client.Episodes;

/// <summary>A book's series in the list of all of them.</summary>
public sealed class SeriesCardModel(string bookId) : Observable
{
    private string _name = "";
    private string _details = "";
    private string? _imageUrl;
    private string _coverBook = "";
    private double _progress;
    private bool _isComingSoon;
    private bool _hasProgress;

    public string BookId { get; } = bookId;
    public string Name { get => _name; private set => Set(ref _name, value); }
    public string Details { get => _details; private set => Set(ref _details, value); }
    public string? ImageUrl { get => _imageUrl; private set => Set(ref _imageUrl, value); }

    /// <summary>The book whose animated cover goes over the picture, or empty where only the picture shows.</summary>
    public string CoverBook { get => _coverBook; private set => Set(ref _coverBook, value); }

    /// <summary>From 0 to 100.</summary>
    public double Progress { get => _progress; private set => Set(ref _progress, value); }

    /// <summary>Nothing to open yet.</summary>
    public bool IsComingSoon { get => _isComingSoon; private set => Set(ref _isComingSoon, value); }

    /// <summary>Whether something of the series was heard, so its bar says how much.</summary>
    public bool HasProgress { get => _hasProgress; private set => Set(ref _hasProgress, value); }

    public string OpenName => $"{Name}, {Details}";

    internal void Update(SeriesCardState state, bool areCoverAnimationsEnabled, AppStrings strings)
    {
        Name = state.Name;
        Details = state.IsComingSoon
            ? strings.Get("episode_series_coming_soon")
            : EpisodeTexts.SeriesOf(state, strings);
        ImageUrl = state.ImageUrl;
        CoverBook = state.IsComingSoon ? "" : SeriesCover.BookOf(BookId, state.ImageUrl, areCoverAnimationsEnabled);
        Progress = state.Percent;
        IsComingSoon = state.IsComingSoon;
        HasProgress = !state.IsComingSoon && state.UnstartedAccess is null;
        Notify(nameof(OpenName));
    }
}

/// <summary>A titled part of the series, or all of them by name.</summary>
public sealed class SeriesSectionModel(string key) : Observable
{
    private string _title = "";

    public string Key { get; } = key;
    public ObservableCollection<SeriesCardModel> Series { get; } = [];

    /// <summary>Empty for the series by name, which have no groups.</summary>
    public string Title { get => _title; private set => Set(ref _title, value); }

    internal void Update(string title, IReadOnlyList<SeriesCardState> series, bool areCoverAnimationsEnabled, AppTexts texts)
    {
        Title = title;
        Series.Match([.. series.Select(card => card.BookId)], card => card.BookId, id => new SeriesCardModel(id));
        for (var i = 0; i < series.Count; i++) Series[i].Update(series[i], areCoverAnimationsEnabled, texts.Strings);
    }
}
