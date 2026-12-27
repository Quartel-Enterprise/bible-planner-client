using BiblePlanner.Client.App;

namespace BiblePlanner.App;

/// <summary>A page of the back stack, drawn over the main screen.</summary>
public interface IRoutePage
{
    void ApplyTexts(AppTexts texts);

    /// <summary>The page is leaving the screen, and what it had open goes with it.</summary>
    void Leave();

    Task GoBackAsync();

    /// <summary>Whether the page had something of its own to leave first, such as the full screen.</summary>
    bool LeaveInner() => false;
}
