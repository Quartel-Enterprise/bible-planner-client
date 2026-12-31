using BiblePlanner.Client.Localization;
using BiblePlanner.Client.Preferences;

namespace BiblePlanner.App.Preferences;

/// <summary>Whether the covers of the books and of their series move, on this device only.</summary>
internal sealed partial class CoverAnimationsSwitch(AppStrings strings, Func<object, Task> send) : DescribedSwitch(
    strings.Get("theme_selection_cover_animations"),
    strings.Get("theme_selection_cover_animations_description"),
    isOn => send(PreferenceEvents.SetCoverAnimations(isOn)))
{
    /// <param name="isOn">Null while there are no covers, and then there is nothing to switch.</param>
    public void Update(bool? isOn)
    {
        Visibility = Visible.With(isOn);
        // Named, or it would be this same method, which also takes what isn't null.
        base.Update(isOn ?? false);
    }
}
