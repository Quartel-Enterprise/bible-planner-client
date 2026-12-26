using BiblePlanner.Client.Localization;
using BiblePlanner.Client.Versions;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Dialogs;

/// <summary>The downloaded Bible versions with a new revision, and which of them to update.</summary>
public sealed partial class PendingUpdatesDialog : RouteDialog
{
    private readonly AppStrings _strings;
    private readonly Func<object, Task> _send;
    private readonly StackPanel _versions = new();

    public PendingUpdatesDialog(AppStrings strings, Func<object, Task> send)
    {
        (_strings, _send) = (strings, send);
        Title = strings.Get("bible_version_updates_available");
        CloseButtonText = strings.Get("bible_version_close");
        DefaultButton = ContentDialogButton.Primary;
        Content = new StackPanel
        {
            Spacing = 12,
            Children =
            {
                new TextBlock
                {
                    Text = strings.Get("bible_version_updates_description"),
                    TextWrapping = TextWrapping.Wrap,
                },
                _versions,
            },
        };
    }

    public void Update(PendingUpdatesState state)
    {
        var count = state.Versions.Count(version => version.IsSelected);
        PrimaryButtonText = _strings.Get("bible_version_update_count", count);
        IsPrimaryButtonEnabled = count > 0;
        // The same boxes while the versions are the same, so the one just clicked keeps the focus.
        if (!_versions.Children.Select(child => (string)((CheckBox)child).Tag).SequenceEqual(state.Versions.Select(version => version.Id)))
        {
            _versions.Children.Clear();
            foreach (var version in state.Versions) _versions.Children.Add(CreateBox(version));
        }
        for (var i = 0; i < state.Versions.Count; i++) ((CheckBox)_versions.Children[i]).IsChecked = state.Versions[i].IsSelected;
    }

    protected override Task ConfirmAsync() => _send(PendingUpdatesEvents.Update);

    protected override Task CancelAsync() => _send(PendingUpdatesEvents.Dismiss);

    private CheckBox CreateBox(PendingUpdateState version)
    {
        var name = version.SizeInBytes is { } size
            ? _strings.Get("bible_version_status_with_size", version.Name, DownloadTexts.Size(size, _strings))
            : version.Name;
        var box = new CheckBox { Content = new TextBlock { Text = name, TextWrapping = TextWrapping.Wrap }, Tag = version.Id };
        box.Click += async (_, _) => await _send(PendingUpdatesEvents.Toggle(version.Id));
        return box;
    }
}
