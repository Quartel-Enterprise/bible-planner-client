namespace BiblePlanner.Client.Reminders;

/// <summary>
/// What the app was opened with, and what the ones opened after it hand over: to the window once there is one, or kept while
/// a reminder's button is answered without any. They come from any thread.
/// </summary>
public sealed class Launches
{
    private readonly Lock _gate = new();
    private readonly List<ReminderLink> _answers = [];
    private Action<NotificationLink?>? _show;
    private bool _isWindowWanted;
    private NotificationLink? _link;

    /// <summary>What the window opens with, null when by itself.</summary>
    public NotificationLink? Link
    {
        get { lock (_gate) return _link; }
    }

    /// <summary>Whether something is still to be done.</summary>
    public bool IsWaiting
    {
        get { lock (_gate) return _isWindowWanted || _answers.Count > 0; }
    }

    /// <param name="link">What was pressed in a notification, null when the app was opened by anything else.</param>
    public void Add(NotificationLink? link)
    {
        Action<NotificationLink?>? show;
        lock (_gate)
        {
            show = _show;
            if (show is null)
            {
                if (link is ReminderLink { IsWindowless: true } answer)
                {
                    _answers.Add(answer);
                }
                else
                {
                    _isWindowWanted = true;
                    // Opened again with nothing to show, it still goes to the day asked for before.
                    _link = link ?? _link;
                }
            }
        }
        show?.Invoke(link);
    }

    /// <summary>Takes the launches to come, once there is a window for them.</summary>
    public void Connect(Action<NotificationLink?> show)
    {
        lock (_gate) _show = show;
    }

    /// <summary>Answers what needs no window.</summary>
    /// <returns>Whether the app was opened for something else too.</returns>
    public async Task<bool> AnswerAsync(Func<IReadOnlyList<ReminderLink>, Task> answer)
    {
        while (true)
        {
            // Who opened the app sees its window before the buttons pressed meanwhile are answered, which it then does.
            lock (_gate)
            {
                if (_isWindowWanted || _answers.Count == 0) return _isWindowWanted;
            }
            await answer(TakeAnswers());
        }
    }

    /// <summary>The buttons pressed that are still to be answered.</summary>
    public IReadOnlyList<ReminderLink> TakeAnswers()
    {
        lock (_gate)
        {
            ReminderLink[] answers = [.. _answers];
            _answers.Clear();
            return answers;
        }
    }
}
