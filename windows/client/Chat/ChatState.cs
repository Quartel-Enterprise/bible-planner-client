using BiblePlanner.Client.Account;

namespace BiblePlanner.Client.Chat;

/// <param name="PendingQuestion">The question sent and not in the thread yet.</param>
/// <param name="RemainingFree">Null for a Pro user, or before it loads.</param>
/// <param name="Failure">Null for the free limit too, which locks the input instead.</param>
public sealed record ChatState(
    string? ConversationId,
    string? ContextLabel,
    IReadOnlyList<ChatMessageState> Messages,
    string? PendingQuestion,
    IReadOnlyList<string> Suggestions,
    string Input,
    ChatInputMode InputMode,
    int CooldownSeconds,
    int? RemainingFree,
    bool IsThinking,
    bool IsAnswering,
    ChatFailure? Failure,
    string Query,
    bool HasConversations,
    IReadOnlyList<ConversationGroupState> ConversationGroups);

public sealed record ChatMessageState(
    string Id,
    string Text,
    IReadOnlyList<ChatQuoteState> Quotes,
    bool IsFromUser,
    bool IsStreaming,
    bool IsFailed);

/// <summary>A stretch of the text that quotes Scripture; End is after its last letter.</summary>
public sealed record ChatQuoteState(int Start, int End);

public enum ChatInputMode
{
    ENABLED,
    COOLDOWN,
    LOCKED,
}

public enum ChatFailure
{
    Offline,
    RateLimited,
}

public enum ConversationGroupKind
{
    Today,
    Yesterday,
    LastSevenDays,
    Month,
}

/// <param name="Month">From 1, with its year; null for the other kinds.</param>
public sealed record ConversationGroupState(
    ConversationGroupKind Kind,
    int? Month,
    int? Year,
    IReadOnlyList<ConversationState> Conversations);

public sealed record ConversationState(string Id, string Title, string? Preview, RelativeTimeState LastActive, bool IsActive);

/// <summary>What happens once on the chat: the thread has something new at its end.</summary>
public sealed record ChatAction(string Type)
{
    public const string ScrollToEnd = "scrollToEnd";
}
