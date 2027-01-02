using BiblePlanner.Client.ReadingPlan;
using BiblePlanner.Client.Reminders;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class ReminderAnswersTests
{
    private static readonly ReminderLink MarkRead = new(ReadingPlanType.BOOKS, 1, 3, ReminderButton.MarkRead);
    private static readonly ReminderLink Snooze = new(ReadingPlanType.BOOKS, 1, 4, ReminderButton.Snooze);

    private static readonly TimeSpan Patience = TimeSpan.FromSeconds(5);

    private readonly FakeTransport _process = new();
    private readonly List<RemindersState> _plans = [];

    [Fact]
    public async Task Plans_what_each_button_changed_and_ends_the_process()
    {
        var answer = SendAsync(MarkRead, Snooze);
        await OpenAsync();

        await WaitForAsync(() => _process.Sent.Count == 5);
        Assert.Equal(
            [
                """{"type":"send","id":2,"event":{"type":"setAllowed","isAllowed":true}}""",
                """{"type":"send","id":2,"event":{"type":"markRead","plan":"BOOKS","weekNumber":1,"dayNumber":3}}""",
                """{"type":"send","id":2,"event":{"type":"snooze","plan":"BOOKS","weekNumber":1,"dayNumber":4}}""",
            ],
            _process.Sent.Skip(2));
        _process.Receive("""{"type":"state","id":2,"state":{"time":"08:30","planned":[],"snoozed":null,"unreadDates":null}}""");
        _process.Receive("""{"type":"action","id":2,"action":{"type":"answered","press":{"type":"markRead","plan":"BOOKS","weekNumber":1,"dayNumber":3}}}""");
        await WaitForAsync(() => _plans.Count == 1);
        Assert.False(answer.IsCompleted);

        _process.Receive("""{"type":"state","id":2,"state":{"time":"08:30","planned":[],"snoozed":null,"unreadDates":[]}}""");
        _process.Receive("""{"type":"action","id":2,"action":{"type":"answered","press":{"type":"markRead","plan":"BOOKS","weekNumber":1,"dayNumber":3}}}""");
        await answer.WaitAsync(Patience, Token);

        Assert.Equal(2, _plans.Count);
        Assert.Equal([], _plans[1].UnreadDates!);
        await _process.Ended.WaitAsync(Patience, Token);
    }

    [Fact]
    public async Task Gives_up_when_the_process_ends_by_itself()
    {
        var answer = SendAsync(MarkRead);
        await OpenAsync();

        _process.End();

        await Assert.ThrowsAsync<IOException>(() => answer.WaitAsync(Patience, Token));
    }

    [Fact]
    public async Task Gives_up_when_the_app_has_no_texts()
    {
        var answer = SendAsync(MarkRead);
        _process.Receive("""{"type":"ready"}""");
        await WaitForAsync(() => _process.Sent.Count == 1);

        _process.Receive("""{"type":"failure","id":1,"message":"no texts"}""");

        await Assert.ThrowsAsync<InvalidOperationException>(() => answer.WaitAsync(Patience, Token));
    }

    private static CancellationToken Token => TestContext.Current.CancellationToken;

    private Task SendAsync(params ReminderLink[] links) => ReminderAnswers.SendAsync(
        _process, areNotificationsAllowed: true, links, (reminders, _) => _plans.Add(reminders));

    private async Task OpenAsync()
    {
        _process.Receive("""{"type":"ready"}""");
        await WaitForAsync(() => _process.Sent.Count == 1);
        var state = File.ReadAllText(ContractTests.PathOf("app-state.json")).Trim();
        _process.Receive($$"""{"type":"state","id":1,"state":{{state}}}""");
        await WaitForAsync(() => _process.Sent.Count >= 2);
    }

    private static async Task WaitForAsync(Func<bool> isDone)
    {
        for (var tries = 0; !isDone() && tries < 500; tries++) await Task.Delay(10, Token);
        Assert.True(isDone());
    }
}
