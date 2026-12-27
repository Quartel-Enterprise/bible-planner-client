using BiblePlanner.Client.App;
using BiblePlanner.Client.Localization;
using BiblePlanner.Client.Preferences;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Preferences;

/// <summary>The app's contrast, beside its theme.</summary>
public sealed class ContrastOptions
{
    private int _selected = -1;

    public ContrastOptions(AppStrings strings, Func<object, Task> send)
    {
        View = new RadioButtons
        {
            Header = strings.Get("theme_selection_contrast"),
            MaxColumns = 3,
            // In the order of AppContrast.
            ItemsSource = Enum.GetValues<AppContrast>()
                .Select(contrast => strings.Get($"theme_selection_contrast_{contrast.ToString().ToLowerInvariant()}"))
                .ToArray(),
        };
        View.SelectionChanged += async (_, _) =>
        {
            // Also raised when the shared state picks it.
            if (View.SelectedIndex < 0 || View.SelectedIndex == _selected) return;
            // Before the state says so, or a click back to the one before would be taken for it.
            _selected = View.SelectedIndex;
            await send(PreferenceEvents.SelectContrast((AppContrast)_selected));
        };
    }

    public RadioButtons View { get; }

    public void Update(AppContrast contrast)
    {
        _selected = (int)contrast;
        View.SelectedIndex = _selected;
    }
}
