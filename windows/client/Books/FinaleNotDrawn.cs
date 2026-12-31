namespace BiblePlanner.Client.Books;

/// <summary>
/// Tells the shared code, once for each finale asked for, that its cover can't be drawn: closing the screen would count it as
/// seen. The cover may have failed long before its finale was asked for.
/// </summary>
internal sealed class FinaleNotDrawn(Func<Task> tell)
{
    private bool _isNotDrawn;

    public Task FollowAsync(bool isFinalePlaying, bool hasCoverFailed)
    {
        var isNotDrawn = isFinalePlaying && hasCoverFailed;
        if (isNotDrawn == _isNotDrawn) return Task.CompletedTask;
        _isNotDrawn = isNotDrawn;
        return isNotDrawn ? tell() : Task.CompletedTask;
    }
}
