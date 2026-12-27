using BiblePlanner.App.Dialogs;
using BiblePlanner.Client.Localization;
using BiblePlanner.Client.Preferences;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Preferences;

/// <summary>A preference with a few options, and whether it goes with the account.</summary>
/// <remarks>A choice counts at once, or only when confirmed in a dialog that has the button for it.</remarks>
public sealed partial class ChoiceDialog<T> : RouteDialog
    where T : notnull
{
    private readonly Func<object, Task> _send;
    private readonly Func<T, string> _nameOf;
    private readonly Func<T, object> _select;
    private readonly RadioButtons _options = new();
    private readonly SyncSwitch _sync;
    private IReadOnlyList<T> _values = [];
    private int _selected = -1;

    public ChoiceDialog(
        AppStrings strings,
        string title,
        string syncDescription,
        Func<T, string> nameOf,
        Func<T, object> select,
        Func<object, Task> send,
        string confirm = "",
        UIElement? more = null)
    {
        (_send, _nameOf, _select) = (send, nameOf, select);
        PrimaryButtonText = confirm;
        DefaultButton = confirm == "" ? ContentDialogButton.None : ContentDialogButton.Primary;
        Title = title;
        CloseButtonText = strings.Get("sheet_close");
        _sync = new SyncSwitch(strings, syncDescription, send);
        var content = new StackPanel { Spacing = 20, MinWidth = 320, Children = { _options } };
        if (more is not null) content.Children.Add(more);
        content.Children.Add(_sync);
        Content = content;
        _options.SelectionChanged += async (_, _) =>
        {
            // Also raised when the shared state picks it.
            if (confirm != "" || _options.SelectedIndex < 0 || _options.SelectedIndex == _selected) return;
            // Before the state says so, or a click back to the one before would be taken for it.
            _selected = _options.SelectedIndex;
            await send(select(_values[_selected]));
        };
    }

    public void Update(IReadOnlyList<T> values, int selected, bool isSyncOn)
    {
        // A state that only says the sync changed must not undo a choice not confirmed yet.
        var isPicked = _selected != selected;
        _selected = selected;
        if (!_values.SequenceEqual(values))
        {
            _values = values;
            _options.ItemsSource = values.Select(_nameOf).ToArray();
        }
        if (isPicked) _options.SelectedIndex = selected;
        _sync.Update(isSyncOn);
    }

    protected override Task ConfirmAsync() =>
        _options.SelectedIndex < 0 ? CancelAsync() : _send(_select(_values[_options.SelectedIndex]));

    protected override Task CancelAsync() => _send(PreferenceEvents.Dismiss);
}
