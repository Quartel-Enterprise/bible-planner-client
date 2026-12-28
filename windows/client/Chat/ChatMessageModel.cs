using System.Globalization;

namespace BiblePlanner.Client.Chat;

/// <summary>A stretch of a message, in the reader's font when it quotes Scripture.</summary>
public sealed record ChatSegment(string Text, bool IsQuote);

/// <summary>A message of the thread, whose text grows while it is written.</summary>
public sealed class ChatMessageModel(string id) : Observable
{
    private const int LongestStart = 60;

    private IReadOnlyList<ChatSegment> _segments = [];
    private bool _isFromUser;
    private bool _isHidden;
    private ChatMessageState? _state;
    private bool _isLast;
    private string? _failure;
    private string? _reportText;
    private string _report = "";
    private string _reportName = "";

    public string Id { get; } = id;
    public IReadOnlyList<ChatSegment> Segments { get => _segments; private set => Set(ref _segments, value); }
    public bool IsFromUser { get => _isFromUser; private set => Set(ref _isFromUser, value); }

    /// <summary>Whether it is the last answer and never came, which the page says with a way to ask again.</summary>
    public bool IsHidden { get => _isHidden; private set => Set(ref _isHidden, value); }

    /// <summary>What reports it, empty for what isn't a whole answer.</summary>
    public string Report { get => _report; private set => Set(ref _report, value); }

    /// <summary>What a screen reader says for the button, with how the answer starts to tell it from the others.</summary>
    public string ReportName { get => _reportName; private set => Set(ref _reportName, value); }

    /// <summary>What it says, as it came.</summary>
    public string Text => _state?.Text ?? "";

    /// <param name="failure">What stands for an answer that never came.</param>
    /// <param name="report">What the button that reports an answer says.</param>
    internal void Update(ChatMessageState state, bool isLast, string failure, string report)
    {
        // The whole thread comes again with every word of an answer, and only the one being written changed.
        if (_state is { } last && isLast == _isLast && failure == _failure && report == _reportText && IsSame(last, state)) return;
        (_state, _isLast, _failure, _reportText) = (state, isLast, failure, report);
        IsFromUser = state.IsFromUser;
        Report = state is { IsFromUser: false, IsStreaming: false, IsFailed: false } ? report : "";
        ReportName = Report == "" ? "" : $"{Report}, {Start(state.Text)}";
        IsHidden = state.IsFailed && isLast;
        var segments = state.IsFailed ? [new ChatSegment(failure, false)] : Cut(state.Text, state.Quotes);
        // An answer being written ends in a caret.
        if (state.IsStreaming) segments.Add(new ChatSegment("▌", false));
        if (!_segments.SequenceEqual(segments)) Segments = segments;
    }

    private static string Start(string text)
    {
        var characters = new StringInfo(text);
        return characters.LengthInTextElements <= LongestStart ? text : $"{characters.SubstringByTextElements(0, LongestStart)}…";
    }

    // The quotes are a new list in every state, which a record compares by reference.
    private static bool IsSame(ChatMessageState first, ChatMessageState second) =>
        first with { Quotes = second.Quotes } == second && first.Quotes.SequenceEqual(second.Quotes);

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
