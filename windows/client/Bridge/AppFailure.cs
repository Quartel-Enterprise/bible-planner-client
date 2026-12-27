using System.Diagnostics;

namespace BiblePlanner.Client.Bridge;

/// <summary>What went wrong in the app, as the bridge reads it.</summary>
public sealed record AppFailure(string Type, string Name, string Message, IReadOnlyList<AppFailureFrame> Frames)
{
    /// <param name="exception">What was thrown.</param>
    /// <param name="details">What WinUI wrote about it, which is all there is when it lost the stack on its way.</param>
    public static AppFailure From(Exception exception, string? details = null)
    {
        // What a task or a reflected call wraps says nothing: the first failure is the one to fix.
        var cause = exception.GetBaseException();
        var frames = new StackTrace(cause, fNeedFileInfo: true).GetFrames();
        return new AppFailure(
            "appFailure",
            cause.GetType().FullName ?? cause.GetType().Name,
            cause.StackTrace is null && !string.IsNullOrWhiteSpace(details) ? details : cause.Message,
            [.. frames.Select(AppFailureFrame.From).OfType<AppFailureFrame>()]);
    }
}
