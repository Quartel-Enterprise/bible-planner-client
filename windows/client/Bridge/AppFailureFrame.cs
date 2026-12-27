using System.Diagnostics;

namespace BiblePlanner.Client.Bridge;

/// <param name="Line">Null in a build without its debug symbols.</param>
public sealed record AppFailureFrame(string Type, string Method, int? Line)
{
    /// <summary>Null for a frame .NET knows nothing about, such as one of Windows' own code.</summary>
    public static AppFailureFrame? From(StackFrame frame)
    {
        if (frame.GetMethod() is not { } method) return null;
        var line = frame.GetFileLineNumber();
        return new AppFailureFrame(method.DeclaringType?.FullName ?? "", method.Name, line == 0 ? null : line);
    }
}
