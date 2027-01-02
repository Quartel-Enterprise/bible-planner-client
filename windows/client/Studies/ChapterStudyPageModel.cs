using BiblePlanner.Client.App;
using BiblePlanner.Client.Help;

namespace BiblePlanner.Client.Studies;

/// <summary>A row of the study that leads somewhere, by its place in the shared code's list.</summary>
public sealed record StudyLinkModel(int Index, string Label, string Text)
{
    /// <summary>What a screen reader says for it.</summary>
    public string Name => Text == "" ? Label : $"{Label}, {Text}";
}

/// <summary>What a chapter's study has to read.</summary>
/// <param name="People">People and places, empty for none.</param>
/// <param name="KeyVerseTitle">Empty for a study without a key verse.</param>
public sealed record ChapterStudyContent(
    string Summary,
    string Context,
    IReadOnlyList<StudyLinkModel> Outline,
    string People,
    string KeyVerseTitle,
    string KeyVerse,
    string KeyVerseCaption,
    IReadOnlyList<StudyLinkModel> References,
    IReadOnlyList<string> Questions);

/// <summary>The study of a chapter: draws nothing, only turns the shared state into what the page binds to.</summary>
public sealed class ChapterStudyPageModel(Func<object, Task> send) : Observable
{
    private readonly LeaveOnce _leave = new(send, StudyEvents.Back, TimeProvider.System);
    private ChapterStudyState? _state;
    private AppTexts? _texts;
    private bool _isLoading = true;
    private string _chapter = "";
    private ChapterStudyContent? _study;
    private ChapterStudyContentState? _shownStudy;
    private AppTexts? _shownTexts;

    public PendingStudyModel Pending { get; } = new(StudyWording.Chapter);
    public bool IsLoading { get => _isLoading; private set => Set(ref _isLoading, value); }
    public string Chapter { get => _chapter; private set => Set(ref _chapter, value); }

    /// <summary>What there is to read; null until then.</summary>
    public ChapterStudyContent? Study { get => _study; private set => Set(ref _study, value); }

    public void UpdateTexts(AppTexts texts)
    {
        _texts = texts;
        Draw();
    }

    public void Update(ChapterStudyState state)
    {
        _state = state;
        Draw();
    }

    public Task GenerateAsync() => Pending.IsBusy ? Task.CompletedTask : send(StudyEvents.Generate);

    public Task RetryAsync() => send(StudyEvents.Retry);

    public Task AskAiAsync() => send(StudyEvents.AskAi);

    public Task OpenSectionAsync(StudyLinkModel section) => send(StudyEvents.OpenSection(section.Index));

    public Task OpenReferenceAsync(StudyLinkModel reference) => send(StudyEvents.OpenReference(reference.Index));

    public Task ShareKeyVerseAsync() => send(StudyEvents.ShareKeyVerse);

    /// <summary>What to tell support about the study; null while there is none.</summary>
    public AiReport? Report()
    {
        if (Study is not { } study || _texts is not { } texts) return null;
        string[] parts =
        [
            study.Summary,
            study.Context,
            string.Join("\n", study.Outline.Select(section => $"{section.Label}: {section.Text}")),
            study.People,
            study.KeyVerseCaption,
            string.Join("\n", study.References.Select(reference => reference.Label)),
            string.Join("\n", study.Questions),
        ];
        return AiReport.Of(
            texts,
            AiContentSource.ChapterStudy,
            $"{texts.Strings.Get("chapter_study_title")}: {Chapter}",
            AiReport.Join(parts));
    }

    public Task GoBackAsync() => _leave.LeaveAsync();

    private void Draw()
    {
        if (_state is not { } state || _texts is not { } texts) return;
        Chapter = $"{texts.BookName(state.BookId)} {state.ChapterNumber}";
        Pending.Update(state.Offer, state.Phase, state.Failure, state.IsStarting, texts.Strings, Chapter);
        // The same one comes again with other states, and drawing it anew would take the focus out of its lists.
        if (state.Study is not { } study) Study = null;
        else if (Study is null || texts != _shownTexts || !IsSame(study, _shownStudy)) Study = ContentOf(study, state, texts);
        (_shownStudy, _shownTexts) = (state.Study, texts);
        IsLoading = state is { Offer: null, Phase: null, Failure: null, Study: null };
    }

    private static bool IsSame(ChapterStudyContentState study, ChapterStudyContentState? shown) =>
        shown is not null
        && (study.Summary, study.Context, study.KeyVerse) == (shown.Summary, shown.Context, shown.KeyVerse)
        && study.Outline.SequenceEqual(shown.Outline)
        && study.PeopleAndPlaces.SequenceEqual(shown.PeopleAndPlaces)
        && study.References.SequenceEqual(shown.References)
        && study.Questions.SequenceEqual(shown.Questions);

    private static ChapterStudyContent ContentOf(ChapterStudyContentState study, ChapterStudyState state, AppTexts texts)
    {
        var strings = texts.Strings;
        var keyVerse = study.KeyVerse;
        var verses = keyVerse is null ? "" : Verses(keyVerse.StartVerse, keyVerse.EndVerse);
        var reference = texts.Reference(state.BookId, state.ChapterNumber, verses);
        return new ChapterStudyContent(
            study.Summary,
            study.Context,
            [.. study.Outline.Select((section, index) =>
                new StudyLinkModel(index, Verses(section.StartVerse, section.EndVerse), section.Title))],
            string.Join(" · ", study.PeopleAndPlaces),
            keyVerse is null ? "" : strings.Get("chapter_study_section_key_verse", $"{state.ChapterNumber}:{verses}"),
            keyVerse?.Text ?? "",
            keyVerse is null ? ""
                : string.IsNullOrWhiteSpace(keyVerse.Note) ? reference
                : strings.Get("chapter_study_key_verse_caption", reference, keyVerse.Note),
            [.. study.References.Select((other, index) => new StudyLinkModel(
                index,
                texts.Reference(other.BookId, other.ChapterNumber, Verses(other.StartVerse, other.EndVerse)),
                ""))],
            study.Questions);
    }

    private static string Verses(int start, int end) => start == end ? $"{start}" : $"{start}-{end}";
}
