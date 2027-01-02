namespace BiblePlanner.Client.Reminders;

/// <summary>What was pressed in the notifications with the window open, until the shared code's process did it.</summary>
public sealed class PressedReminders
{
    private readonly List<ReminderLink> _waiting = [];
    // Told to the process, which may end before it says each one is done.
    private readonly List<ReminderLink> _unanswered = [];

    public void Add(ReminderLink link) => _waiting.Add(link);

    /// <summary>What to tell the process now.</summary>
    public IReadOnlyList<ReminderLink> Send()
    {
        ReminderLink[] sent = [.. _waiting];
        _waiting.Clear();
        _unanswered.AddRange(sent.Where(link => link.IsWindowless));
        return sent;
    }

    /// <summary>The process did the oldest button it was told.</summary>
    public void Answer()
    {
        if (_unanswered.Count > 0) _unanswered.RemoveAt(0);
    }

    /// <summary>
    /// The process is gone, so what it didn't answer waits for the next one. Marking a day twice changes nothing, and putting
    /// it off again only moves the hour.
    /// </summary>
    public void TakeBack()
    {
        _waiting.InsertRange(0, _unanswered);
        _unanswered.Clear();
    }

    /// <summary>The buttons to answer with no window, as it is going away.</summary>
    public IReadOnlyList<ReminderLink> TakeWindowless()
    {
        var answers = _waiting.FindAll(link => link.IsWindowless);
        _waiting.RemoveAll(link => link.IsWindowless);
        return answers;
    }
}
