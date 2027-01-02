using System.Collections.ObjectModel;
using BiblePlanner.Client.Account;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Connection;
using BiblePlanner.Client.Help;
using BiblePlanner.Client.Localization;

namespace BiblePlanner.Client.Chat;

/// <summary>The chat about a reading: draws nothing, only turns the shared state into what the page binds to.</summary>
public sealed class ChatPageModel(Func<object, Task> send, TimeProvider time) : Observable
{
    private static readonly string[] Months =
    [
        "january", "february", "march", "april", "may", "june",
        "july", "august", "september", "october", "november", "december",
    ];

    private readonly LeaveOnce _leave = new(send, ChatEvents.Back, time);
    private readonly EchoedText _echoedInput = new();
    // The draft on its way, until a state says it was taken.
    private string? _sent;
    // The last search told, which a state may not have caught up with yet.
    private string _query = "";
    private ChatState? _state;
    private AppTexts? _texts;
    private IReadOnlyList<ConversationGroupState> _groupStates = [];
    private AppTexts? _groupTexts;
    private string? _conversationId;
    private string _context = "";
    private string _welcome = "";
    private string _placeholder = "";
    private string _pending = "";
    private bool _isThinking;
    private bool _isAnswering;
    private string _failureTitle = "";
    private string _failure = "";
    private ConnectionCause? _cause;
    private bool _canRetry;
    private IReadOnlyList<string> _firstSuggestions = [];
    private IReadOnlyList<string> _laterSuggestions = [];
    private string _suggestionsText = "";
    private string _input = "";
    private bool _isInputEnabled;
    private bool _canSend;
    private string _status = "";
    private string _subscribe = "";
    private IReadOnlyList<ConversationGroupModel> _groups = [];
    private string _emptyTitle = "";
    private string _emptyText = "";

    public ObservableCollection<ChatMessageModel> Messages { get; } = [];

    /// <summary>The conversation on screen, null for a new one.</summary>
    public string? ConversationId { get => _conversationId; private set => Set(ref _conversationId, value); }

    /// <summary>What the answers are about.</summary>
    public string Context { get => _context; private set => Set(ref _context, value); }

    public string Welcome { get => _welcome; private set => Set(ref _welcome, value); }
    public string Placeholder { get => _placeholder; private set => Set(ref _placeholder, value); }

    /// <summary>The question on its way, empty for none.</summary>
    public string Pending { get => _pending; private set => Set(ref _pending, value); }

    public bool IsThinking { get => _isThinking; private set => Set(ref _isThinking, value); }

    /// <summary>From sending a question to the end of its answer.</summary>
    public bool IsAnswering { get => _isAnswering; private set => Set(ref _isAnswering, value); }

    /// <summary>Empty when nothing failed.</summary>
    public string FailureTitle { get => _failureTitle; private set => Set(ref _failureTitle, value); }

    public string Failure { get => _failure; private set => Set(ref _failure, value); }

    /// <summary>Why the connection failed the answer; null when it isn't what did.</summary>
    public ConnectionCause? Cause { get => _cause; private set => Set(ref _cause, value); }

    /// <summary>Not after too many questions, which only waiting solves.</summary>
    public bool CanRetry { get => _canRetry; private set => Set(ref _canRetry, value); }

    /// <summary>What to ask first, under the welcome.</summary>
    public IReadOnlyList<string> FirstSuggestions { get => _firstSuggestions; private set => Set(ref _firstSuggestions, value); }

    /// <summary>What else to ask, once there is a thread.</summary>
    public IReadOnlyList<string> LaterSuggestions { get => _laterSuggestions; private set => Set(ref _laterSuggestions, value); }

    public string SuggestionsText { get => _suggestionsText; private set => Set(ref _suggestionsText, value); }
    public string Input { get => _input; private set => Set(ref _input, value); }
    public bool IsInputEnabled { get => _isInputEnabled; private set => Set(ref _isInputEnabled, value); }
    public bool CanSend { get => _canSend; private set => Set(ref _canSend, value); }

    /// <summary>What is left for free, or how long to wait; empty for nothing to say.</summary>
    public string Status { get => _status; private set => Set(ref _status, value); }

    /// <summary>What leads to the paywall, empty while there are questions left.</summary>
    public string Subscribe { get => _subscribe; private set => Set(ref _subscribe, value); }

    public IReadOnlyList<ConversationGroupModel> Groups { get => _groups; private set => Set(ref _groups, value); }

    /// <summary>Why there are no conversations; empty when there are.</summary>
    public string EmptyTitle { get => _emptyTitle; private set => Set(ref _emptyTitle, value); }

    public string EmptyText { get => _emptyText; private set => Set(ref _emptyText, value); }

    public void UpdateTexts(AppTexts texts)
    {
        _texts = texts;
        Draw();
    }

    public void Update(ChatState state)
    {
        _state = state;
        // The draft goes at once, and the state that repeated it may never have come. One from before it was typed has no
        // draft either, and the next one brings it back.
        if (_sent is not null && state.Input == "")
        {
            if (_echoedInput.Text == _sent) _echoedInput.Reset();
            _sent = null;
        }
        _echoedInput.Sync(state.Input);
        Draw();
    }

    /// <param name="text">As the text box has it, which ends a line with a carriage return alone.</param>
    public Task ChangeInputAsync(string text)
    {
        var input = LineBreaks.Normalize(text);
        if (!_echoedInput.Change(input)) return Task.CompletedTask;
        Input = input;
        DrawSend();
        return send(ChatEvents.ChangeInput(input));
    }

    /// <summary>Whether a text box with this text already shows the draft.</summary>
    public bool IsInputText(string text) => LineBreaks.Normalize(text) == LineBreaks.Normalize(Input);

    /// <summary>Sends the draft, which stays when it can't be sent.</summary>
    public Task SendAsync()
    {
        if (!CanSend) return Task.CompletedTask;
        _sent = Input;
        return send(ChatEvents.Send(Input));
    }

    public Task AskAsync(string suggestion) => IsInputEnabled && !IsAnswering
        ? send(ChatEvents.AskSuggestion(suggestion))
        : Task.CompletedTask;

    public Task RetryAsync() => send(ChatEvents.Retry);

    public Task SubscribeAsync() => send(ChatEvents.Subscribe);

    public Task OpenHistoryAsync() => send(ChatEvents.OpenHistory);

    public Task SearchAsync(string query)
    {
        if (query == _query) return Task.CompletedTask;
        _query = query;
        return send(ChatEvents.Search(query));
    }

    public Task StartConversationAsync() => send(ChatEvents.StartConversation);

    public Task OpenConversationAsync(ConversationModel conversation) => conversation.IsActive
        ? Task.CompletedTask
        : send(ChatEvents.OpenConversation(conversation.Id));

    public Task RenameAsync(ConversationModel conversation, string title) =>
        send(ChatEvents.RenameConversation(conversation.Id, title));

    public Task DeleteAsync(ConversationModel conversation) => send(ChatEvents.DeleteConversation(conversation.Id));

    /// <summary>What to tell support about a whole answer; null for any other message.</summary>
    public AiReport? ReportOf(ChatMessageModel message)
    {
        if (message.Report == "" || _texts is not { } texts) return null;
        var title = texts.Strings.Get("chat_title");
        var place = _state?.ContextLabel is { } about ? $"{title}: {about}" : title;
        return AiReport.Of(texts, AiContentSource.Chat, place, message.Text);
    }

    public Task GoBackAsync() => _leave.LeaveAsync();

    private void Draw()
    {
        if (_state is not { } state || _texts is not { } texts) return;
        var strings = texts.Strings;
        ConversationId = state.ConversationId;
        Context = state.ContextLabel is { } about ? strings.Get("chat_context_chip", about) : strings.Get("chat_context_empty");
        Welcome = state.ContextLabel is { } reading
            ? strings.Get("windows_chat_welcome", reading)
            : strings.Get("chat_welcome_generic");
        Placeholder = state.ContextLabel is { } asked
            ? strings.Get("chat_input_placeholder_with_context", asked)
            : strings.Get("chat_input_placeholder_generic");
        Messages.Match([.. state.Messages.Select(message => message.Id)], message => message.Id, id => new ChatMessageModel(id));
        var (failure, report) = (strings.Get("chat_failed_message"), strings.Get("windows_report"));
        for (var i = 0; i < state.Messages.Count; i++)
        {
            Messages[i].Update(state.Messages[i], i == state.Messages.Count - 1, failure, report);
        }
        Pending = state.PendingQuestion ?? "";
        IsThinking = state.IsThinking;
        IsAnswering = state.IsAnswering;
        DrawFailure(state, strings);
        DrawSuggestions(state, strings);
        DrawInput(state, strings);
        DrawGroups(state, texts);
    }

    private void DrawFailure(ChatState state, AppStrings strings)
    {
        // A question the server took fails with its answer, and not as a question that wasn't sent.
        var isUnanswered = !state.IsAnswering && state.Messages is [.., { IsFailed: true }];
        var failure = state.Failure ?? (isUnanswered ? ChatFailure.Generic : null);
        var cause = failure == ChatFailure.Generic ? state.FailureCause : null;
        Cause = cause;
        CanRetry = failure == ChatFailure.Generic;
        FailureTitle = failure switch
        {
            ChatFailure.Generic => cause is { } told ? ConnectionTexts.Title(told, strings) : strings.Get("chat_failed_title"),
            ChatFailure.RateLimited => strings.Get("chat_rate_limit_title"),
            _ => "",
        };
        Failure = failure switch
        {
            ChatFailure.Generic => cause is { } why ? ConnectionTexts.Message(why, strings) : strings.Get("chat_failed_message"),
            ChatFailure.RateLimited => strings.Get("chat_rate_limit_message"),
            _ => "",
        };
    }

    private void DrawSuggestions(ChatState state, AppStrings strings)
    {
        IReadOnlyList<string> first = state.Messages.Count == 0 && !state.IsAnswering ? state.Suggestions : [];
        IReadOnlyList<string> later = state.Messages.Count > 0 && state.InputMode == ChatInputMode.ENABLED ? state.Suggestions : [];
        // The same ones come again with every word of an answer.
        if (!first.SequenceEqual(FirstSuggestions)) FirstSuggestions = first;
        if (!later.SequenceEqual(LaterSuggestions)) LaterSuggestions = later;
        SuggestionsText = later.Count == 1
            ? strings.Get("chat_suggestion_bar_single")
            : strings.Get("chat_suggestion_bar_many", later.Count);
    }

    private void DrawInput(ChatState state, AppStrings strings)
    {
        Input = _echoedInput.Text;
        IsInputEnabled = state.InputMode == ChatInputMode.ENABLED;
        Status = state switch
        {
            { InputMode: ChatInputMode.COOLDOWN } => strings.Get("chat_cooldown_input", state.CooldownSeconds),
            { InputMode: ChatInputMode.LOCKED } => strings.GetPlural("chat_free_questions_left", 0),
            { RemainingFree: { } remaining } => strings.GetPlural("chat_free_questions_left", remaining),
            _ => "",
        };
        Subscribe = state.InputMode == ChatInputMode.LOCKED ? strings.Get("chat_locked_input") : "";
        DrawSend();
    }

    private void DrawSend() => CanSend = IsInputEnabled && !IsAnswering && !string.IsNullOrWhiteSpace(Input);

    private void DrawGroups(ChatState state, AppTexts texts)
    {
        var strings = texts.Strings;
        EmptyTitle = state switch
        {
            { ConversationGroups.Count: > 0 } => "",
            { HasConversations: true } => strings.Get("chat_no_conversations_found"),
            _ => strings.Get("chat_no_conversations_title"),
        };
        EmptyText = EmptyTitle == "" || state.HasConversations ? "" : strings.Get("chat_no_conversations_body");
        // The same ones come again with every word of an answer.
        if (_groupTexts == texts && IsSame(_groupStates, state.ConversationGroups)) return;
        (_groupStates, _groupTexts) = (state.ConversationGroups, texts);
        Groups =
        [
            .. state.ConversationGroups.Select(group => new ConversationGroupModel(
                TitleOf(group, strings),
                [.. group.Conversations.Select(conversation => new ConversationModel(
                    conversation.Id,
                    conversation.Title,
                    LineBreaks.Join(conversation.Preview ?? ""),
                    TimeOf(conversation.LastActive, texts),
                    conversation.IsActive,
                    $"{strings.Get("chat_conversation_options")}, {conversation.Title}"))])),
        ];
    }

    // "Active now" is what a device says; a conversation of this minute has a time, "Now".
    private static string TimeOf(RelativeTimeState time, AppTexts texts) =>
        time.Kind == RelativeTimeKind.Now ? texts.Strings.Get("windows_chat_now") : RelativeTimeTexts.Of(time, texts);

    private string TitleOf(ConversationGroupState group, AppStrings strings)
    {
        switch (group.Kind)
        {
            case ConversationGroupKind.Today:
                return strings.Get("date_today");
            case ConversationGroupKind.Yesterday:
                return strings.Get("date_yesterday");
            case ConversationGroupKind.LastSevenDays:
                return strings.Get("chat_bucket_last_seven_days");
            default:
                var month = strings.Get($"chat_{Months[(group.Month ?? 1) - 1]}");
                // One of an earlier year would read as that month of this one.
                return group.Year is not { } year || year == time.GetLocalNow().Year
                    ? month
                    : strings.Get("chat_bucket_month_year", month, year);
        }
    }

    private static bool IsSame(IReadOnlyList<ConversationGroupState> first, IReadOnlyList<ConversationGroupState> second) =>
        first.Count == second.Count
        && first.Zip(second).All(pair =>
            (pair.First.Kind, pair.First.Month, pair.First.Year) == (pair.Second.Kind, pair.Second.Month, pair.Second.Year)
            && pair.First.Conversations.SequenceEqual(pair.Second.Conversations));
}
