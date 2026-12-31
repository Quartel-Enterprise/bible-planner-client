using BiblePlanner.Client.App;

namespace BiblePlanner.Client.Books;

/// <summary>A book that was just finished: draws nothing, only turns the shared state into what the dialog shows.</summary>
public sealed class BookFinaleModel(AppTexts texts, Func<object, Task> send)
{
    private readonly FinaleNotDrawn _notDrawn = new(() => send(BookFinaleEvents.FailCover));
    private LoadedBookFinaleState? _state;

    public bool IsLoaded => _state is not null;

    public string Book => _state?.BookId ?? "";

    public string Title => _state is { } finale ? texts.Strings.Get("windows_book_finale_title", texts.BookName(finale.BookId)) : "";

    /// <summary>Which passages inspired the cover, empty for no line. The finale's only joins them once it was seen.</summary>
    public string Passages => _state is { } finale
        ? string.Concat(CoverPassagePart.LineOf(finale.BookId, finale.CoverPassages, texts).Select(part => part.Text))
        : "";

    public bool MovesCover => _state?.AreCoverAnimationsEnabled == true;

    public bool IsCheckVisible => _state?.Cover.IsCheckVisible == true;

    /// <summary>Whether the finale was seen. Until then nothing says that there is one.</summary>
    public bool IsFinaleVisible => _state?.Cover.IsFinaleVisible == true;

    public bool IsFinalePlaying => _state?.IsFinalePlaying == true;

    public void Update(BookFinaleState state) => _state = state.Loaded;

    /// <summary>The share to color: where the last chapter found it until it is drawn, so the color is seen to rise from there.</summary>
    /// <param name="moves">False where nothing moves, and there is no rise to see.</param>
    public double ReadShare(bool isDrawn, bool moves) => _state switch
    {
        null => 0,
        { IsFinalePlaying: true } finale when moves && !isDrawn => finale.InitialReadShare,
        var finale => finale.Cover.ReadShare,
    };

    /// <summary>Follows whether the cover's files can't be drawn, which leaves its finale for the next visit.</summary>
    public Task FollowCoverAsync(bool hasFailed) => _notDrawn.FollowAsync(IsFinalePlaying, hasFailed);

    public Task EndFinaleAsync() => send(BookFinaleEvents.EndFinale);

    public Task ReplayFinaleAsync() => send(BookFinaleEvents.ReplayFinale);

    public Task ContinueAsync() => send(BookFinaleEvents.Continue);

    public Task CloseAsync() => send(BookFinaleEvents.Close);
}
