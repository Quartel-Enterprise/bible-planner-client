using BiblePlanner.Client.Account;
using BiblePlanner.Client.Chat;
using BiblePlanner.Client.Connection;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class ChatPageModelTests
{
    private static readonly ChatState Empty = new(
        ConversationId: null,
        ContextLabel: "Genesis 1-3",
        Messages: [],
        PendingQuestion: null,
        Suggestions: ["Who wrote it?", "What is a day?"],
        Input: "",
        ChatInputMode.ENABLED,
        CooldownSeconds: 0,
        RemainingFree: 3,
        IsThinking: false,
        IsAnswering: false,
        Failure: null,
        FailureCause: null,
        Query: "",
        HasConversations: false,
        ConversationGroups: []);

    private static readonly ConversationState Today = new(
        "c1", "The creation", "It says", new RelativeTimeState(RelativeTimeKind.HoursAgo, 2, null), IsActive: true);

    private static readonly ConversationState Older = new(
        "c2", "The flood", null, new RelativeTimeState(RelativeTimeKind.Yesterday, null, null), IsActive: false);

    private readonly Recorder _shared = new();
    private readonly ChatPageModel _model;

    public ChatPageModelTests()
    {
        _model = new ChatPageModel(_shared.SendAsync, new FixedTime());
        _model.UpdateTexts(Recorder.Texts());
        _model.Update(Empty);
    }

    [Fact]
    public void Welcomes_with_the_reading_and_what_to_ask()
    {
        Assert.Equal("Context of Genesis 1-3", _model.Context);
        Assert.Contains("(Genesis 1-3)", _model.Welcome, StringComparison.Ordinal);
        Assert.EndsWith("click a suggestion.", _model.Welcome, StringComparison.Ordinal);
        Assert.Equal("Ask about Genesis 1-3…", _model.Placeholder);
        Assert.Equal(["Who wrote it?", "What is a day?"], _model.FirstSuggestions);
        Assert.Empty(_model.LaterSuggestions);
        Assert.Equal(("3 free questions left", false), (_model.Status, _model.CanSend));

        _model.Update(Empty with { ContextLabel = null, RemainingFree = null });

        Assert.Equal("Ask about any reading in your plan or about the Bible", _model.Context);
        Assert.Equal(("Ask about your readings…", ""), (_model.Placeholder, _model.Status));
    }

    [Fact]
    public async Task Sends_what_was_typed_last_and_clears_it_once_it_was_taken()
    {
        await _model.ChangeInputAsync("Who?");
        await _model.ChangeInputAsync("Who?");
        await _model.SendAsync();
        _model.Update(Empty with { Input = "Who?" });
        Assert.Equal("Who?", _model.Input);

        _model.Update(Empty with { IsAnswering = true, PendingQuestion = "Who?", IsThinking = true });

        Assert.Equal(("", "Who?", true), (_model.Input, _model.Pending, _model.IsThinking));
        Assert.Equal(["""{"type":"changeInput","text":"Who?"}""", """{"type":"send","text":"Who?"}"""], _shared.Sent);
    }

    [Fact]
    public async Task Clears_what_was_sent_before_the_shared_code_ever_repeated_it()
    {
        await _model.ChangeInputAsync("Who?");
        await _model.SendAsync();
        _model.Update(Empty with { IsAnswering = true });
        Assert.Equal("", _model.Input);

        await _model.ChangeInputAsync("And why?");
        _model.Update(Empty with { IsAnswering = true, IsThinking = true });
        Assert.Equal("And why?", _model.Input);
    }

    [Fact]
    public async Task Clears_what_was_sent_even_when_it_failed_at_once()
    {
        await _model.ChangeInputAsync("Who?");
        await _model.SendAsync();
        _model.Update(Empty with { Failure = ChatFailure.Generic });

        Assert.Equal(("", true), (_model.Input, _model.CanRetry));
    }

    [Fact]
    public async Task Brings_back_a_draft_an_older_state_cleared()
    {
        await _model.ChangeInputAsync("Who?");
        await _model.SendAsync();
        _model.Update(Empty with { RemainingFree = 2 });
        _model.Update(Empty with { Input = "Who?" });

        Assert.Equal("Who?", _model.Input);
    }

    [Fact]
    public async Task Keeps_what_was_sent_until_someone_logs_in()
    {
        await _model.ChangeInputAsync("Who?");
        await _model.SendAsync();
        _model.Update(Empty with { Input = "Who?" });

        Assert.Equal(("Who?", true), (_model.Input, _model.CanSend));
    }

    [Fact]
    public async Task Sends_nothing_while_it_would_not_be_taken()
    {
        await _model.ChangeInputAsync("  ");
        await _model.SendAsync();
        await _model.ChangeInputAsync("Who?");
        _shared.Sent.Clear();
        foreach (var state in (ChatState[])
                 [
                     Empty with { Input = "Who?", IsAnswering = true },
                     Empty with { Input = "Who?", InputMode = ChatInputMode.COOLDOWN, CooldownSeconds = 9 },
                     Empty with { Input = "Who?", InputMode = ChatInputMode.LOCKED },
                 ])
        {
            _model.Update(state);
            await _model.SendAsync();
            await _model.AskAsync("Who wrote it?");
        }

        Assert.Empty(_shared.Sent);
    }

    [Fact]
    public void Says_why_nothing_can_be_asked()
    {
        _model.Update(Empty with { InputMode = ChatInputMode.COOLDOWN, CooldownSeconds = 9, Failure = ChatFailure.RateLimited });
        Assert.Equal(("Wait 9s to send again", false), (_model.Status, _model.IsInputEnabled));
        Assert.Equal(("Hold on a moment", false), (_model.FailureTitle, _model.CanRetry));

        _model.Update(Empty with { InputMode = ChatInputMode.LOCKED, RemainingFree = 0 });
        Assert.Equal(("0 free questions left", false), (_model.Status, _model.IsInputEnabled));
        Assert.Equal(("", "Subscribe to keep asking"), (_model.FailureTitle, _model.Subscribe));

        _model.Update(Empty with { Failure = ChatFailure.Generic });
        Assert.Equal(("The answer didn't come", true, ""), (_model.FailureTitle, _model.CanRetry, _model.Subscribe));
    }

    [Theory]
    [InlineData(ConnectionCause.Offline, "You're offline", "Connect to go on.")]
    [InlineData(ConnectionCause.Unconfirmed, "We couldn't reach the server", "It may be your connection or a problem on our side.")]
    public void Says_why_the_connection_failed_the_answer(ConnectionCause cause, string title, string message)
    {
        _model.Update(Empty with { Failure = ChatFailure.Generic, FailureCause = cause });

        Assert.Equal((cause, title, message, true), (_model.Cause, _model.FailureTitle, _model.Failure, _model.CanRetry));

        _model.Update(Empty);

        Assert.Equal((null, "", ""), (_model.Cause, _model.FailureTitle, _model.Failure));
    }

    [Fact]
    public void Says_why_an_accepted_question_got_no_answer()
    {
        var failed = Answer("", 0, 0) with { Quotes = [], IsFailed = true };

        _model.Update(Empty with { Messages = [Question, failed], FailureCause = ConnectionCause.SlowNetwork });

        Assert.Equal((ConnectionCause.SlowNetwork, "Your internet is slow", true), (_model.Cause, _model.FailureTitle, _model.CanRetry));
    }

    [Fact]
    public void Keeps_the_old_texts_for_a_failure_without_a_cause()
    {
        _model.Update(Empty with { Failure = ChatFailure.Generic });

        Assert.Equal(
            (null, "The answer didn't come", "Something went wrong. Try again."),
            (_model.Cause, _model.FailureTitle, _model.Failure));
    }

    [Fact]
    public void Tells_too_many_questions_over_the_connection()
    {
        _model.Update(Empty with { Failure = ChatFailure.RateLimited, FailureCause = ConnectionCause.Server });

        Assert.Equal((null, "Hold on a moment", false), (_model.Cause, _model.FailureTitle, _model.CanRetry));
    }

    [Fact]
    public void Writes_an_answer_as_it_comes_with_its_quotes_apart()
    {
        _model.Update(Empty with { Messages = [Question, Answer("It says In the", 8, 14) with { IsStreaming = true }] });
        var answer = _model.Messages[1];
        Assert.Equal(
            [new ChatSegment("It says ", false), new ChatSegment("In the", true), new ChatSegment("▌", false)],
            answer.Segments);

        _model.Update(Empty with { Messages = [Question, Answer("It says In the beginning.", 8, 24)] });

        Assert.Same(answer, _model.Messages[1]);
        Assert.Equal(
            [new ChatSegment("It says ", false), new ChatSegment("In the beginning", true), new ChatSegment(".", false)],
            answer.Segments);
        Assert.Equal((true, false), (_model.Messages[0].IsFromUser, answer.IsFromUser));
        Assert.Empty(_model.FirstSuggestions);
        Assert.Equal("Suggestions (2)", _model.SuggestionsText);
    }

    [Fact]
    public void Reports_a_whole_answer_with_its_reading()
    {
        var writing = Answer("It says", 0, 2) with { IsStreaming = true };
        _model.Update(Empty with { Messages = [Question, writing] });
        Assert.Equal(["", ""], _model.Messages.Select(message => message.Report));

        _model.Update(Empty with { Messages = [Question, Answer("It says more", 0, 2)] });
        Assert.Equal(["", "Report"], _model.Messages.Select(message => message.Report));
        Assert.Equal(["", "Report, It says more"], _model.Messages.Select(message => message.ReportName));
        var body = Uri.UnescapeDataString(_model.ReportOf(_model.Messages[1])!.Url);
        Assert.EndsWith("Assistant: Genesis 1-3\r\n\r\nIt says more", body, StringComparison.Ordinal);

        var failed = Answer("", 0, 0) with { Quotes = [], IsFailed = true };
        _model.Update(Empty with { ContextLabel = null, Messages = [Question, failed, Question with { Id = "m3" }] });
        Assert.Equal(["", "", ""], _model.Messages.Select(message => message.Report));
        Assert.All(_model.Messages, message => Assert.Null(_model.ReportOf(message)));

        _model.Update(Empty with { ContextLabel = null, Messages = [Question, Answer(new string('a', 80), 0, 2)] });
        body = Uri.UnescapeDataString(_model.ReportOf(_model.Messages[1])!.Url);
        Assert.Contains("---\r\nAssistant\r\n\r\naaa", body, StringComparison.Ordinal);
        Assert.Equal($"Report, {new string('a', 60)}…", _model.Messages[1].ReportName);
    }

    [Fact]
    public void Offers_to_ask_again_when_an_accepted_question_got_no_answer()
    {
        var failed = Answer("", 0, 0) with { Quotes = [], IsFailed = true };
        _model.Update(Empty with { Messages = [Question, failed] });

        Assert.Equal(("The answer didn't come", true), (_model.FailureTitle, _model.CanRetry));
        Assert.True(_model.Messages[1].IsHidden);

        _model.Update(Empty with { Messages = [Question, failed], IsAnswering = true });
        Assert.Equal("", _model.FailureTitle);

        _model.Update(Empty with { Messages = [Question, failed, Question with { Id = "m3" }] });
        Assert.Equal("", _model.FailureTitle);
        Assert.False(_model.Messages[1].IsHidden);
        Assert.Equal("Something went wrong. Try again.", Assert.Single(_model.Messages[1].Segments).Text);
    }

    [Fact]
    public void Lists_a_conversation_on_one_line_for_its_title_and_one_for_its_preview()
    {
        _model.Update(Empty with
        {
            HasConversations = true,
            ConversationGroups =
            [
                new ConversationGroupState(
                    ConversationGroupKind.Today,
                    null,
                    null,
                    [Today with { Title = "The\ncreation", Preview = "It says so.\n\nThe silence\r\nis meant. " }]),
            ],
        });

        var conversation = _model.Groups[0].Conversations[0];
        Assert.Equal(("The creation", "It says so. The silence is meant."), (conversation.TitleLine, conversation.Preview));
        Assert.Equal("The\ncreation", conversation.Title);
    }

    [Theory]
    [InlineData("en", "Now")]
    [InlineData("pt-BR", "Agora")]
    [InlineData("es", "Ahora")]
    public void Says_now_for_a_conversation_of_this_minute_not_active_now(string language, string time)
    {
        _model.UpdateTexts(Recorder.Texts(language));

        _model.Update(Empty with
        {
            HasConversations = true,
            ConversationGroups =
            [
                new ConversationGroupState(
                    ConversationGroupKind.Today,
                    null,
                    null,
                    [Today with { LastActive = new RelativeTimeState(RelativeTimeKind.Now, null, null) }]),
            ],
        });

        Assert.Equal(time, _model.Groups[0].Conversations[0].Time);
    }

    [Fact]
    public void Lists_the_conversations_by_when_they_were()
    {
        Assert.Equal("No conversations yet", _model.EmptyTitle);

        var state = Empty with
        {
            HasConversations = true,
            ConversationGroups =
            [
                new ConversationGroupState(ConversationGroupKind.Today, null, null, [Today]),
                new ConversationGroupState(ConversationGroupKind.Yesterday, null, null, [Older]),
                new ConversationGroupState(ConversationGroupKind.LastSevenDays, null, null, []),
                new ConversationGroupState(ConversationGroupKind.Month, 11, 2026, []),
                new ConversationGroupState(ConversationGroupKind.Month, 12, 2025, []),
            ],
        };
        _model.Update(state);

        Assert.Equal(
            ["Today", "Yesterday", "Last 7 days", "November", "December 2025"],
            _model.Groups.Select(group => group.Title));
        Assert.Equal("The creation, It says, 2 hours ago", _model.Groups[0].Conversations[0].Name);
        Assert.Equal("The flood, Yesterday", _model.Groups[1].Conversations[0].Name);
        Assert.Equal(("", ""), (_model.EmptyTitle, _model.EmptyText));

        var groups = _model.Groups;
        _model.Update(state with
        {
            ConversationGroups = [.. state.ConversationGroups.Select(group => group with { Conversations = [.. group.Conversations] })],
        });
        Assert.Same(groups, _model.Groups);

        _model.Update(Empty with { HasConversations = true, Query = "xyz" });
        Assert.Equal(("No conversations found", ""), (_model.EmptyTitle, _model.EmptyText));
    }

    [Fact]
    public async Task Sends_what_was_clicked()
    {
        var other = new ConversationModel("c2", "The flood", "", "", IsActive: false, "");
        await _model.AskAsync("Who wrote it?");
        await _model.RetryAsync();
        await _model.OpenHistoryAsync();
        await _model.SearchAsync("");
        await _model.SearchAsync("flood");
        await _model.StartConversationAsync();
        await _model.OpenConversationAsync(other);
        await _model.OpenConversationAsync(other with { IsActive = true });
        await _model.RenameAsync(other, "Noah");
        await _model.DeleteAsync(other);
        await _model.GoBackAsync();
        await _model.GoBackAsync();

        Assert.Equal(
            [
                """{"type":"askSuggestion","text":"Who wrote it?"}""",
                """{"type":"retry"}""",
                """{"type":"openHistory"}""",
                """{"type":"search","query":"flood"}""",
                """{"type":"startConversation"}""",
                """{"type":"openConversation","id":"c2"}""",
                """{"type":"renameConversation","id":"c2","title":"Noah"}""",
                """{"type":"deleteConversation","id":"c2"}""",
                """{"type":"back"}""",
            ],
            _shared.Sent);
    }

    private static ChatMessageState Question => new("m1", "Who?", [], IsFromUser: true, IsStreaming: false, IsFailed: false);

    private static ChatMessageState Answer(string text, int start, int end) =>
        new("m2", text, [new ChatQuoteState(start, end)], IsFromUser: false, IsStreaming: false, IsFailed: false);

    private sealed class FixedTime : TimeProvider
    {
        public override TimeZoneInfo LocalTimeZone => TimeZoneInfo.Utc;

        public override DateTimeOffset GetUtcNow() => new(2026, 12, 26, 12, 0, 0, TimeSpan.Zero);
    }
}
