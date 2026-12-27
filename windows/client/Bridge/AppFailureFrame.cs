using System.Diagnostics;
using System.Reflection;

namespace BiblePlanner.Client.Bridge;

/// <param name="Line">Null in a build without its debug symbols.</param>
public sealed record AppFailureFrame(string Type, string Method, int? Line)
{
    /// <summary>Null for a frame .NET knows nothing about, such as one of Windows' own code.</summary>
    public static AppFailureFrame? From(StackFrame frame)
    {
        if (frame.GetMethod() is not { } method) return null;
        var line = frame.GetFileLineNumber();
        var (type, name) = NameOf(method);
        return new AppFailureFrame(type, name, line == 0 ? null : line);
    }

    // An async method runs in a class the compiler names after it with a number (<StartAsync>d__42) that moves from one
    // build to the next, which would make each release's crashes new ones to the reports.
    private static (string Type, string Method) NameOf(MethodBase method)
    {
        var type = method.DeclaringType;
        if (method.Name == "MoveNext" && type is { DeclaringType: { } owner } && type.Name.StartsWith('<'))
        {
            var end = type.Name.IndexOf('>');
            if (end > 1) return (owner.FullName ?? "", type.Name[1..end]);
        }
        return (type?.FullName ?? "", method.Name);
    }
}
