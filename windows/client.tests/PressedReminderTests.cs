using BiblePlanner.Client.ReadingPlan;
using BiblePlanner.Client.Reminders;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class PressedReminderTests
{
    private static readonly ReminderLink Day = new(ReadingPlanType.BOOKS, 1, 3);
    private static readonly ReminderLink MarkRead = Day with { Button = ReminderButton.MarkRead };
    private static readonly ReminderLink Snooze = Day with { Button = ReminderButton.Snooze };

    private readonly Launches _launches = new();
    private readonly PressedNotifications _pressed = new();
    private readonly List<ReminderLink> _answered = [];

    [Fact]
    public async Task Answers_a_button_with_no_window_and_the_ones_pressed_meanwhile()
    {
        _launches.Add(MarkRead);

        var opens = await _launches.AnswerAsync(links =>
        {
            if (_answered.Count == 0) _launches.Add(Snooze);
            return AnswerAsync(links);
        });

        Assert.Equal((false, false), (opens, _launches.IsWaiting));
        Assert.Equal([MarkRead, Snooze], _answered);
    }

    [Fact]
    public async Task Leaves_to_the_window_what_comes_after_it_is_wanted()
    {
        _launches.Add(MarkRead);

        var opens = await _launches.AnswerAsync(links =>
        {
            _launches.Add(Day);
            // From the Start menu, by who saw nothing open yet.
            _launches.Add(null);
            _launches.Add(Snooze);
            return AnswerAsync(links);
        });

        Assert.True(opens);
        Assert.Equal(Day, _launches.Link);
        Assert.Equal([MarkRead], _answered);
        Assert.Equal([Snooze], _launches.TakeAnswers());
    }

    [Fact]
    public void Hands_every_launch_to_the_window_once_there_is_one()
    {
        List<NotificationLink?> shown = [];
        _launches.Connect(shown.Add);

        _launches.Add(MarkRead);
        _launches.Add(null);

        Assert.Equal([MarkRead, null], shown);
        Assert.False(_launches.IsWaiting);
    }

    [Fact]
    public void Tells_the_next_process_only_what_the_last_one_did_not_answer()
    {
        _pressed.Add(Day);
        _pressed.Add(MarkRead);
        _pressed.Add(Snooze);
        Assert.Equal([Day, MarkRead, Snooze], _pressed.Send());
        Assert.Empty(_pressed.Send());

        // The last one told ends first.
        _pressed.Answer(Snooze);
        _pressed.TakeBack();

        Assert.Equal([MarkRead], _pressed.Send());
    }

    [Fact]
    public void Keeps_the_day_to_open_when_the_buttons_are_answered_without_the_window()
    {
        _pressed.Add(Day);
        _pressed.Add(MarkRead);

        Assert.Equal([MarkRead], _pressed.TakeWindowless());

        Assert.Empty(_pressed.TakeWindowless());
        Assert.Equal([Day], _pressed.Send());
    }

    private Task AnswerAsync(IReadOnlyList<ReminderLink> links)
    {
        _answered.AddRange(links);
        return Task.CompletedTask;
    }
}
