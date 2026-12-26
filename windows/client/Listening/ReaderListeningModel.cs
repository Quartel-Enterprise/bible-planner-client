using BiblePlanner.Client.App;
using BiblePlanner.Client.Reader;

namespace BiblePlanner.Client.Listening;

/// <summary>What the reader follows of the voice: marks the verse and the word being read on the reader's own verses.</summary>
public sealed class ReaderListeningModel(ReaderPageModel reader, Func<object, Task> send) : Observable
{
    private ReaderListeningState? _state;
    private AppTexts? _texts;
    private VerseModel? _verse;
    private bool _isShown = true;
    private bool _isAvailable;
    private bool _isListening;
    private string _listenText = "";
    private string _backText = "";
    private string _finished = "";
    private string _finishedHint = "";

    public bool IsAvailable { get => _isAvailable; private set => Set(ref _isAvailable, value); }

    /// <summary>Whether a chapter is being listened to, in this text or not.</summary>
    public bool IsListening { get => _isListening; private set => Set(ref _isListening, value); }

    /// <summary>What the button does for the chapter in view.</summary>
    public string ListenText { get => _listenText; private set => Set(ref _listenText, value); }

    /// <summary>The verse being read, null when it isn't in this text.</summary>
    public VerseModel? Verse { get => _verse; private set => Set(ref _verse, value); }

    /// <summary>What goes back to it once the person scrolled away.</summary>
    public string BackText { get => _backText; private set => Set(ref _backText, value); }

    /// <summary>The chapter heard to its end that can be marked as read, empty for none.</summary>
    public string Finished { get => _finished; private set => Set(ref _finished, value); }

    /// <summary>What plays after it, or that it was heard whole.</summary>
    public string FinishedHint { get => _finishedHint; private set => Set(ref _finishedHint, value); }

    public void UpdateTexts(AppTexts texts)
    {
        _texts = texts;
        Refresh();
    }

    public void Update(ReaderListeningState state)
    {
        _state = state;
        Refresh();
    }

    /// <summary>
    /// Whether the reader is the page in view. Under another one it draws nothing, though its screen stays open: the shared
    /// code moves the reader on to the next chapter from there.
    /// </summary>
    public void Show(bool isShown)
    {
        _isShown = isShown;
        Refresh();
    }

    /// <summary>Again after the reader's text changed, whose verses may be others.</summary>
    public void Refresh()
    {
        if (!_isShown || _state is not { } state || _texts is not { } texts) return;
        var session = state.Session;
        var shown = reader.ShownChapter;
        IsAvailable = state.IsAvailable;
        IsListening = session is not null;
        ListenText = texts.Strings.Get(
            session is not null && shown == new ChapterLinkState(session.BookId, session.ChapterNumber)
                ? "read_listening_open_player"
                : "read_listening_listen");
        var chapter = FindChapter(session);
        var verse = chapter?.Verses.FirstOrDefault(verse => verse.Number == session?.VerseNumber);
        if (verse != _verse) _verse?.StopReading();
        // The other versions have other words in its place.
        var isSameText = string.Equals(chapter?.VersionId, session?.VersionId, StringComparison.OrdinalIgnoreCase);
        var word = isSameText && session?.Word is { Target: ListeningWordTarget.VERSE } spoken
            ? new PhraseSpanState(spoken.Start, spoken.End)
            : null;
        verse?.Read(word);
        BackText = session is null || verse is null
            ? ""
            : texts.Strings.Get("read_listening_back_to_verse", ListeningTexts.PlaceOf(session, texts));
        Finished = state.FinishedChapter is { } finished
            ? texts.Strings.Get("read_listening_finish_offer_title", ListeningTexts.NameOf(finished, texts))
            : "";
        FinishedHint = state.PlayingChapter is { } playing
            ? texts.Strings.Get("read_listening_finish_offer_continuing", ListeningTexts.NameOf(playing, texts))
            : texts.Strings.Get("read_listening_finish_offer_done");
        // Last, so who follows it finds the rest.
        Verse = verse;
    }

    public Task ListenAsync() => reader.ShownChapter is { } chapter
        ? send(ListeningEvents.Listen(chapter.BookId, chapter.ChapterNumber))
        : Task.CompletedTask;

    public Task MarkFinishedAsReadAsync() => _state?.FinishedChapter is { } chapter
        ? reader.MarkHeardAsync(chapter)
        : Task.CompletedTask;

    public Task DismissFinishedAsync() => send(ListeningEvents.DismissFinished);

    private ReaderChapterModel? FindChapter(ListeningSessionState? session) => session is
        { Status: ListeningStatus.PLAYING or ListeningStatus.PREPARING or ListeningStatus.PAUSED or ListeningStatus.INTERRUPTED }
        ? reader.Chapters.FirstOrDefault(chapter =>
            chapter.Chapter == new ChapterLinkState(session.BookId, session.ChapterNumber))
        : null;
}
