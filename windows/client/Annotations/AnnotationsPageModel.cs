using System.Collections.ObjectModel;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Verses;

namespace BiblePlanner.Client.Annotations;

public sealed record TypeItem(AnnotationTypeFilter Type, string Text, bool IsSelected);

/// <param name="IsDimmed">Whether it marks nothing, or another color is the selected one.</param>
public sealed record ColorItem(string Key, HighlightColor Color, string Name, bool IsSelected, bool IsDimmed);

/// <param name="BookId">Null for every book.</param>
public sealed record BookItem(string? BookId, string Text, bool IsSelected);

public sealed record PeriodItem(AnnotationPeriod Period, string Text, bool IsSelected);

/// <summary>A Bible version with marks of its own.</summary>
public sealed record OtherVersionItem(string Id, string Text, string UseText);

/// <summary>The range the picker starts from, which no day after the last one can be in.</summary>
public sealed record RangePickerState(DateOnly? Start, DateOnly? End, DateOnly LatestDate);

/// <summary>What was highlighted, saved or noted: draws nothing, only turns the shared state into what the page binds to.</summary>
public sealed class AnnotationsPageModel(Func<object, Task> send) : Observable
{
    private readonly EchoedText _echoedSearch = new();
    private readonly LeaveOnce _leave = new(send, AnnotationsEvents.Back, TimeProvider.System);
    private AnnotationsState? _state;
    private AppTexts? _texts;
    private bool _isLoading = true;
    private bool _isEmpty;
    private bool _hasAnnotations;
    private bool _hasActiveFilters;
    private bool _isBookSelected;
    private bool _isPeriodSelected;
    private string _count = "";
    private string _emptyTitle = "";
    private string _emptyMessage = "";
    private string _noResultsTitle = "";
    private string _noResultsHint = "";
    private string _search = "";
    private string _book = "";
    private string _period = "";
    private string _removalTitle = "";
    private IReadOnlyList<TypeItem> _types = [];
    private IReadOnlyList<ColorItem> _colors = [];
    private IReadOnlyList<BookItem> _books = [];
    private IReadOnlyList<PeriodItem> _periods = [];
    private IReadOnlyList<OtherVersionItem> _otherVersions = [];
    private RangePickerState? _rangePicker;

    public ObservableCollection<AnnotationGroupModel> Groups { get; } = [];
    public bool IsLoading { get => _isLoading; private set => Set(ref _isLoading, value); }

    /// <summary>Whether nothing was ever marked in this version.</summary>
    public bool IsEmpty { get => _isEmpty; private set => Set(ref _isEmpty, value); }

    public bool HasAnnotations { get => _hasAnnotations; private set => Set(ref _hasAnnotations, value); }
    public bool HasActiveFilters { get => _hasActiveFilters; private set => Set(ref _hasActiveFilters, value); }
    public bool IsBookSelected { get => _isBookSelected; private set => Set(ref _isBookSelected, value); }
    public bool IsPeriodSelected { get => _isPeriodSelected; private set => Set(ref _isPeriodSelected, value); }

    /// <summary>How many are shown, empty for none.</summary>
    public string Count { get => _count; private set => Set(ref _count, value); }

    public string EmptyTitle { get => _emptyTitle; private set => Set(ref _emptyTitle, value); }
    public string EmptyMessage { get => _emptyMessage; private set => Set(ref _emptyMessage, value); }

    /// <summary>Says no passage matches the search and the filters, empty when one does.</summary>
    public string NoResultsTitle { get => _noResultsTitle; private set => Set(ref _noResultsTitle, value); }

    public string NoResultsHint { get => _noResultsHint; private set => Set(ref _noResultsHint, value); }
    public string Search { get => _search; private set => Set(ref _search, value); }
    public string Book { get => _book; private set => Set(ref _book, value); }
    public string Period { get => _period; private set => Set(ref _period, value); }

    /// <summary>What the removal dialog asks, empty while it is closed.</summary>
    public string RemovalTitle { get => _removalTitle; private set => Set(ref _removalTitle, value); }

    public IReadOnlyList<TypeItem> Types { get => _types; private set => Set(ref _types, value); }
    public IReadOnlyList<ColorItem> Colors { get => _colors; private set => Set(ref _colors, value); }
    public IReadOnlyList<BookItem> Books { get => _books; private set => Set(ref _books, value); }
    public IReadOnlyList<PeriodItem> Periods { get => _periods; private set => Set(ref _periods, value); }
    public IReadOnlyList<OtherVersionItem> OtherVersions { get => _otherVersions; private set => Set(ref _otherVersions, value); }

    /// <summary>Null while the range picker is closed.</summary>
    public RangePickerState? RangePicker { get => _rangePicker; private set => Set(ref _rangePicker, value); }

    public void UpdateTexts(AppTexts texts)
    {
        _texts = texts;
        Draw();
    }

    public void Update(AnnotationsState state)
    {
        _state = state;
        _echoedSearch.Sync(state.SearchQuery);
        Draw();
    }

    public Task SearchAsync(string query)
    {
        if (!_echoedSearch.Change(query)) return Task.CompletedTask;
        Search = query;
        return send(AnnotationsEvents.Search(query));
    }

    public Task SelectTypeAsync(TypeItem item) => send(AnnotationsEvents.SelectType(item.Type));

    public Task SelectColorAsync(ColorItem item) => send(AnnotationsEvents.SelectColor(item.Key));

    public Task OpenBooksAsync() => send(AnnotationsEvents.OpenBooks);

    public Task SelectBookAsync(BookItem item) => send(AnnotationsEvents.SelectBook(item.BookId));

    public Task OpenPeriodsAsync() => send(AnnotationsEvents.OpenPeriods);

    public Task SelectPeriodAsync(PeriodItem item) => send(AnnotationsEvents.SelectPeriod(item.Period));

    public Task DismissMenuAsync() => send(AnnotationsEvents.DismissMenu);

    public Task ApplyRangeAsync(DateOnly start, DateOnly? end) => send(AnnotationsEvents.ApplyRange(start, end));

    public Task DismissRangeAsync() => send(AnnotationsEvents.DismissRange);

    public Task ClearFiltersAsync() => send(AnnotationsEvents.ClearFilters);

    public Task OpenAsync(AnnotationModel item) => send(AnnotationsEvents.Open(item.Key));

    public Task OpenItemMenuAsync(AnnotationModel item) => send(AnnotationsEvents.OpenItemMenu(item.Key));

    public Task DismissItemMenuAsync() => send(AnnotationsEvents.DismissItemMenu);

    public Task OpenInChapterAsync(AnnotationModel item) => send(AnnotationsEvents.OpenInChapter(item.Key));

    public Task OpenNoteAsync(AnnotationModel item) => send(AnnotationsEvents.OpenNote(item.Key));

    public Task ShareAsync(AnnotationModel item) => send(AnnotationsEvents.Share(item.Key));

    public Task RemoveAsync(AnnotationModel item) => send(AnnotationsEvents.Remove(item.Key));

    public Task ConfirmRemovalAsync() => send(AnnotationsEvents.ConfirmRemoval);

    public Task CancelRemovalAsync() => send(AnnotationsEvents.CancelRemoval);

    public Task UseVersionAsync(OtherVersionItem item) => send(AnnotationsEvents.UseVersion(item.Id));

    public Task GoBackAsync() => _leave.LeaveAsync();

    private void Draw()
    {
        if (_state is not { } state || _texts is not { } texts) return;
        var strings = texts.Strings;
        Search = _echoedSearch.Text;
        RemovalTitle = state.PendingRemoval is { } removal
            ? strings.Get("annotations_remove_title", texts.Reference(removal.BookId, removal.ChapterNumber, removal.VerseNumbers))
            : "";
        IsLoading = state.Content is null;
        if (state.Content is not { } content) return;
        DrawFilters(content, texts);
        RangePicker = state.IsRangePickerOpen
            ? new RangePickerState(content.RangeStart, content.RangeEnd, content.Today)
            : null;
        Count = content.ShownCount > 0 ? strings.GetPlural("annotations_item_count", content.ShownCount) : "";
        IsEmpty = content.TotalCount == 0;
        HasAnnotations = !IsEmpty;
        var isElsewhere = content.OtherVersions.Count > 0;
        EmptyTitle = strings.Get(isElsewhere ? "annotations_other_versions_empty_title" : "annotations_empty_title");
        EmptyMessage = strings.Get(isElsewhere ? "annotations_other_versions_empty_body" : "annotations_empty_body");
        var query = state.SearchQuery.Trim();
        NoResultsTitle = IsEmpty || content.ShownCount > 0 ? ""
            : query == "" ? strings.Get("annotations_no_results_title")
            : strings.Get("annotations_no_results_query", query);
        NoResultsHint = strings.Get(
            query == "" ? "annotations_no_results_filters_hint" : "annotations_no_results_query_hint");
        // Not over a search that found nothing, which they would seem to answer.
        OtherVersionItem[] otherVersions = NoResultsTitle != "" ? [] :
        [
            .. content.OtherVersions.Select(version => new OtherVersionItem(
                version.Id,
                strings.GetPlural("annotations_other_version_count", version.Count, version.Abbreviation),
                strings.Get("annotations_other_version_use", version.Abbreviation))),
        ];
        if (!OtherVersions.SequenceEqual(otherVersions)) OtherVersions = otherVersions;
        Groups.Match(
            [.. content.Groups.Select(AnnotationGroupModel.KeyOf)],
            group => group.Key,
            key => new AnnotationGroupModel(key));
        for (var i = 0; i < content.Groups.Count; i++) Groups[i].Update(content.Groups[i], texts);
    }

    private void DrawFilters(AnnotationsContentState content, AppTexts texts)
    {
        var strings = texts.Strings;
        TypeItem[] types =
        [
            .. content.Types.Select(filter => new TypeItem(
                filter.Type,
                strings.Get($"annotations_type_{filter.Type.ToString().ToLowerInvariant()}"),
                filter.IsSelected)),
        ];
        if (!Types.SequenceEqual(types)) Types = types;

        var isAnyColorSelected = content.Colors.Any(filter => filter.IsSelected);
        List<ColorItem> colors = [];
        foreach (var filter in content.Colors)
        {
            // One the shared code adds later has no swatch here.
            if (HighlightColor.From(filter.Color) is not { } color) continue;
            var name = filter.Color.Hue is null
                ? strings.Get($"annotations_color_{filter.Color.Key}")
                : strings.Get("annotations_color_custom");
            colors.Add(new ColorItem(
                filter.Color.Key,
                color,
                strings.Get("annotations_color_filter", name),
                filter.IsSelected,
                !filter.IsSelected && (isAnyColorSelected || filter.Count == 0)));
        }
        if (!Colors.SequenceEqual(colors)) Colors = colors;

        BookItem[] books =
        [
            .. content.Books.Select(filter => new BookItem(
                filter.BookId,
                $"{(filter.BookId is { } id ? texts.BookName(id) : strings.Get("annotations_filter_all_books"))} ({filter.Count})",
                filter.IsSelected)),
        ];
        if (!Books.SequenceEqual(books)) Books = books;
        var bookId = content.Books.FirstOrDefault(filter => filter.IsSelected)?.BookId;
        IsBookSelected = bookId is not null;
        Book = bookId is null ? strings.Get("annotations_filter_book") : texts.BookName(bookId);

        string PeriodText(AnnotationPeriod period) => period == AnnotationPeriod.CUSTOM && RangeText(content, texts) is { } range
            ? range
            : strings.Get($"annotations_period_{period.ToString().ToLowerInvariant()}");
        PeriodItem[] periods =
        [
            .. content.Periods.Select(filter => new PeriodItem(
                filter.Period,
                // Nothing to count before a range is applied.
                filter.Period == AnnotationPeriod.CUSTOM && content.RangeStart is null
                    ? PeriodText(filter.Period)
                    : $"{PeriodText(filter.Period)} ({filter.Count})",
                filter.IsSelected)),
        ];
        if (!Periods.SequenceEqual(periods)) Periods = periods;
        var period = content.Periods.FirstOrDefault(filter => filter.IsSelected)?.Period ?? AnnotationPeriod.ANY;
        IsPeriodSelected = period != AnnotationPeriod.ANY;
        Period = IsPeriodSelected ? PeriodText(period) : strings.Get("annotations_filter_date");
        HasActiveFilters = content.HasActiveFilters;
    }

    private static string? RangeText(AnnotationsContentState content, AppTexts texts)
    {
        if (content is not { RangeStart: { } start, RangeEnd: { } end }) return null;
        string Text(DateOnly date) => date.Year == content.Today.Year ? texts.ShortDate(date)! : texts.DateWithYear(date);
        return start == end ? Text(start) : $"{Text(start)} – {Text(end)}";
    }
}
