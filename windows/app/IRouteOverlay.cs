namespace BiblePlanner.App;

/// <summary>What the top of the back stack draws over a page: a dialog or a menu.</summary>
public interface IRouteOverlay
{
    /// <summary>Its entry left the stack, so it closes with nothing to say.</summary>
    void Dismiss();

    /// <summary>Closes a menu the person goes back from; false for a dialog, which has its own answers.</summary>
    bool Close();
}
