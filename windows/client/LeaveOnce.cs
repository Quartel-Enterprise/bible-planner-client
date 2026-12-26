namespace BiblePlanner.Client;

/// <summary>
/// Sends a page's way back once: the page leaves when the shared code answers, and a second one meanwhile would leave the
/// screen below too. A page still there after a while can be left again, since something over it may have left instead.
/// </summary>
internal sealed class LeaveOnce(Func<object, Task> send, object leaveEvent, TimeProvider time)
{
    // Far longer than an answer takes.
    private static readonly TimeSpan AnswerTime = TimeSpan.FromSeconds(1);
    private long? _leftAt;

    public async Task LeaveAsync()
    {
        if (_leftAt is { } leftAt && time.GetElapsedTime(leftAt) < AnswerTime) return;
        _leftAt = time.GetTimestamp();
        try
        {
            await send(leaveEvent);
        }
        catch
        {
            // One that never reached the shared code mustn't leave the page without a way back.
            _leftAt = null;
            throw;
        }
    }
}
