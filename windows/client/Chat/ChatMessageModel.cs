namespace BiblePlanner.Client.Chat;

/// <summary>A stretch of a message, in the reader's font when it quotes Scripture.</summary>
public sealed record ChatSegment(string Text, bool IsQuote);

/// <summary>A message of the thread, whose text grows while it is written.</summary>
public sealed class ChatMessageModel(string id) : Observable
{
    private IReadOnlyList<ChatSegment> _segments = [];
    private bool _isFromUser;
    private bool _isHidden;

    public string Id { get; } = id;
    public IReadOnlyList<ChatSegment> Segments { get => _segments; private set => Set(ref _segments, value); }
    public bool IsFromUser { get => _isFromUser; private set => Set(ref _isFromUser, value); }

    /// <summary>Whether it is the last answer and never came, which the page says with a way to ask again.</summary>
    public bool IsHidden { get => _isHidden; private set => Set(ref _isHidden, value); }

    /// <param name="failure">What stands for an answer that never came.</param>
    internal void Update(ChatMessageState state, bool isLast, string failure)
    {
        IsFromUser = state.IsFromUser;
        IsHidden = state.IsFailed && isLast;
        var segments = state.IsFailed ? [new ChatSegment(failure, false)] : Cut(state.Text, state.Quotes);
        // An answer being written ends in a caret.
        if (state.IsStreaming) segments.Add(new ChatSegment("▌", false));
        if (!_segments.SequenceEqual(segments)) Segments = segments;
    }

    /// <param name="quotes">Sorted, apart from each other and inside the text.</param>
    private static List<ChatSegment> Cut(string text, IReadOnlyList<ChatQuoteState> quotes)
    {
        var segments = new List<ChatSegment>();
        var end = 0;
        foreach (var quote in quotes)
        {
            if (quote.Start > end) segments.Add(new ChatSegment(text[end..quote.Start], false));
            segments.Add(new ChatSegment(text[quote.Start..quote.End], true));
            end = quote.End;
        }
        if (end < text.Length) segments.Add(new ChatSegment(text[end..], false));
        return segments;
    }
}
