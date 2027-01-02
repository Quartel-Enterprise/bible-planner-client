using System.Text.Json;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Bridge;
using BiblePlanner.Client.Localization;

namespace BiblePlanner.Client.Reminders;

/// <summary>Answers the buttons of a notification pressed with the app closed: the shared code runs only for that.</summary>
public static class ReminderAnswers
{
    // Far longer than a cold start and the answer take, so only a process that hangs meets it.
    private static readonly TimeSpan Timeout = TimeSpan.FromSeconds(60);

    /// <param name="transport">The process of the shared code, which this ends.</param>
    /// <param name="areNotificationsAllowed">Whether Windows shows this app's notifications.</param>
    /// <param name="plan">Plans the notifications again, since what was pressed changes them.</param>
    public static async Task SendAsync(
        IBridgeTransport transport,
        bool areNotificationsAllowed,
        IReadOnlyList<ReminderLink> links,
        Action<RemindersState, AppTexts> plan)
    {
        // What the process says comes in one line at a time, so nothing here needs a thread of its own.
        await using var bridge = new BridgeClient(transport, show => show());
        var texts = new TaskCompletionSource<AppTexts>(TaskCreationOptions.RunContinuationsAsynchronously);
        var answers = new TaskCompletionSource(TaskCreationOptions.RunContinuationsAsynchronously);
        var unanswered = links.Count;
        void Fail(Exception exception)
        {
            texts.TrySetException(exception);
            answers.TrySetException(exception);
            // Only one of them may be waited for.
            _ = (texts.Task.Exception, answers.Task.Exception);
        }
        bridge.Stopped += Fail;
        await bridge.StartAsync().WaitAsync(Timeout);
        await bridge.OpenAsync<AppState>(
            "app",
            null,
            state => texts.TrySetResult(new AppTexts(new AppStrings(state.Locale), state)),
            _ => { },
            message => Fail(new InvalidOperationException(message)));
        // Before the reminders, which are written in the app's language.
        var written = await texts.Task.WaitAsync(Timeout);
        var screen = await bridge.OpenAsync<RemindersState>(
            "reminders",
            null,
            state => plan(state, written),
            action =>
            {
                var isAnswer = action.Deserialize<RemindersAction>(BridgeJson.Options)?.Type == RemindersAction.Answered;
                if (isAnswer && --unanswered == 0) answers.TrySetResult();
            },
            message => Fail(new InvalidOperationException(message)));
        await screen.SendAsync(ReminderEvents.SetAllowed(areNotificationsAllowed));
        foreach (var link in links) await screen.SendAsync(ReminderEvents.Press(link));
        await answers.Task.WaitAsync(Timeout);
    }
}
