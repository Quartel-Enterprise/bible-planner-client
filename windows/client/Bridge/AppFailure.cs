using System.Diagnostics;

namespace BiblePlanner.Client.Bridge;

/// <summary>What went wrong in the app, as the bridge reads it.</summary>
public sealed record AppFailure(string Type, string Name, string Message, IReadOnlyList<AppFailureFrame> Frames)
{
    public static AppFailure From(Exception exception)
    {
        // What a task or a reflected call wraps says nothing: the first failure is the one to fix.
        var cause = exception.GetBaseException();
        var frames = new StackTrace(cause, fNeedFileInfo: true).GetFrames();
        return new AppFailure(
            "appFailure",
            cause.GetType().FullName ?? cause.GetType().Name,
            cause.Message,
            [.. frames.Select(AppFailureFrame.From).OfType<AppFailureFrame>()]);
    }
}
