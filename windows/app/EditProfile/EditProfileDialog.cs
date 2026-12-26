using BiblePlanner.App.Dialogs;
using BiblePlanner.Client.EditProfile;
using BiblePlanner.Client.Localization;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.EditProfile;

/// <summary>What of the profile to change: each one gives way to a dialog of its own.</summary>
public sealed partial class EditProfileDialog : RouteDialog
{
    private readonly Func<object, Task> _send;

    public EditProfileDialog(AppStrings strings, Func<object, Task> send)
    {
        _send = send;
        Title = strings.Get("edit_profile_title");
        CloseButtonText = strings.Get("edit_profile_close");
        Content = new StackPanel
        {
            Spacing = 8,
            MinWidth = 320,
            Children =
            {
                OptionButton.Create("\uE8AC", strings.Get("edit_profile_change_name"), "", () => send(EditProfileEvents.ChangeName)),
                OptionButton.Create("\uE91B", strings.Get("edit_profile_change_image"), "", () => send(EditProfileEvents.ChangePhoto)),
            },
        };
    }

    protected override Task ConfirmAsync() => CancelAsync();

    protected override Task CancelAsync() => _send(EditProfileEvents.Close);
}
