using BiblePlanner.Client.Connection;

namespace BiblePlanner.App.Connection;

/// <summary>
/// What every page's failure needs from the window: the shared code's side, which is another with each process, and when
/// what is in view may have changed.
/// </summary>
internal static class Connections
{
    /// <summary>Null while there is no process.</summary>
    public static ConnectionCenter? Center { get; private set; }

    /// <summary>A page came into view or left it, or the process changed.</summary>
    public static event Action? ViewsMoved;

    /// <summary>The person came back to the window, perhaps from Windows' settings.</summary>
    public static event Action? Returned;

    public static void Connect(ConnectionCenter? center)
    {
        Center = center;
        ViewsMoved?.Invoke();
    }

    public static void MoveViews() => ViewsMoved?.Invoke();

    public static void Return() => Returned?.Invoke();
}
