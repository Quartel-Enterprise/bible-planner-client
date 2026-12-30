using BiblePlanner.Client.App;

namespace BiblePlanner.Client.Reader;

public sealed class ReaderChapterModel(ChapterLinkState chapter, ReaderStyle style) : Observable
{
    private IReadOnlyList<VerseModel> _verses = [];
    private string _book = "";
    private string _title = "";
    private bool _isRead;
    private string _readText = "";
    private string _studyText = "";
    private string _freeStudies = "";
    private string _studyName = "";
    private bool _isOpeningStudy;
    private bool _hasReadButton;

    /// <summary>Which chapter it is, whatever is drawn around it.</summary>
    public ChapterLinkState Chapter { get; } = chapter;

    /// <summary>The Bible version of its text.</summary>
    public string VersionId { get; private set; } = "";

    public string Number { get; } = chapter.ChapterNumber.ToString(System.Globalization.CultureInfo.InvariantCulture);

    /// <summary>The book's name in capitals, over the number.</summary>
    public string Book { get => _book; private set => Set(ref _book, value); }

    public string Title { get => _title; private set => Set(ref _title, value); }
    public bool IsRead { get => _isRead; private set => Set(ref _isRead, value); }
    public string ReadText { get => _readText; private set => Set(ref _readText, value); }

    /// <summary>What opens the chapter's study.</summary>
    public string StudyText { get => _studyText; private set => Set(ref _studyText, value); }

    /// <summary>How many studies are left for free, empty when this one takes none of them.</summary>
    public string FreeStudies { get => _freeStudies; private set => Set(ref _freeStudies, value); }

    /// <summary>What a screen reader says for the button that opens the study, with what is left for free.</summary>
    public string StudyName { get => _studyName; private set => Set(ref _studyName, value); }

    /// <summary>Whether a study, of any chapter, was asked for and is still on its way.</summary>
    public bool IsOpeningStudy { get => _isOpeningStudy; private set => Set(ref _isOpeningStudy, value); }

    /// <summary>While reading vertically, each chapter ends with its own.</summary>
    public bool HasReadButton { get => _hasReadButton; private set => Set(ref _hasReadButton, value); }

    /// <summary>New ones only when the text itself changed, so a read mark or a highlight leaves the text where it is.</summary>
    public IReadOnlyList<VerseModel> Verses { get => _verses; private set => Set(ref _verses, value); }

    internal void Update(ReaderChapterState state, ReaderSettingsState settings, bool isOpeningStudy, AppTexts texts)
    {
        IsOpeningStudy = isOpeningStudy;
        VersionId = state.VersionId;
        var book = texts.BookName(state.BookId);
        Book = book.ToUpper(texts.Strings.Culture);
        Title = $"{book} {Number}";
        IsRead = state.IsRead;
        ReadText = texts.Strings.Get(state.IsRead ? "read_status_read" : "read_mark_as_read");
        StudyText = texts.Strings.Get("read_chapter_study_card_title");
        FreeStudies = state.FreeStudiesLeft is { } left ? texts.Strings.Get("read_study_badge_free", left) : "";
        StudyName = FreeStudies == "" ? StudyText : $"{StudyText}, {FreeStudies}";
        HasReadButton = settings.IsVerticalReadingEnabled;
        var isSameText = Verses.Count == state.Verses.Count
                         && Verses.Zip(state.Verses).All(pair => pair.First.HasTextOf(pair.Second));
        VerseModel[] verses = isSameText
            ? [.. Verses]
            : [.. state.Verses.Select(verse => new VerseModel(verse, this, style))];
        for (var i = 0; i < verses.Length; i++) verses[i].Update(state.Verses[i], settings.IsNoteIconEnabled, texts);
        if (!isSameText) Verses = verses;
    }
}
