using BiblePlanner.App.Dialogs;
using BiblePlanner.Client.EditProfile;
using BiblePlanner.Client.Localization;
using Microsoft.UI;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Microsoft.Windows.Storage.Pickers;

namespace BiblePlanner.App.EditProfile;

/// <summary>Where the profile's photo comes from. A picked one goes on to be framed, on a page of its own.</summary>
public sealed partial class PhotoSourceDialog : RouteDialog
{
    private readonly Func<object, Task> _send;
    private readonly AppStrings _strings;
    private readonly nint _window;
    private readonly InfoBar _error = new() { Severity = InfoBarSeverity.Error, IsClosable = false };
    private readonly Button _provider;
    private readonly Button _remove;
    private readonly StackPanel _options;
    // The crop page deletes it, unless the shared code never gets that far with it.
    private string? _photo;

    public PhotoSourceDialog(AppStrings strings, nint window, Func<object, Task> send)
    {
        (_send, _strings, _window) = (send, strings, window);
        Title = strings.Get("edit_profile_photo_title");
        CloseButtonText = strings.Get("edit_profile_cancel");
        _provider = OptionButton.Create("\uE77B", strings.Get("edit_profile_photo_use_provider"), "", () => ChangeAsync(PhotoSourceEvents.UseProvider));
        _remove = OptionButton.Create("\uE74D", strings.Get("edit_profile_photo_remove"), "", () => ChangeAsync(PhotoSourceEvents.Remove));
        _options = new StackPanel
        {
            Spacing = 8,
            Children = { _provider, OptionButton.Create("\uE8B9", strings.Get("edit_profile_photo_gallery"), "", PickAsync), _remove },
        };
        Content = new StackPanel { Spacing = 12, MinWidth = 320, Children = { _error, _options } };
    }

    public void Update(PhotoSourceState state)
    {
        _provider.Visibility = Visible.When(state.CanUseProvider);
        _remove.Visibility = Visible.When(state.CanRemove);
    }

    /// <summary>A photo the shared code refused, which leaves the dialog open for another one.</summary>
    public void ShowError(EditProfileMessage message)
    {
        if (_photo is { } photo) PhotoFile.Delete(photo);
        _photo = null;
        _error.Message = PhotoAction.TextOf(message, _strings);
        _error.IsOpen = true;
        SetEnabled(true);
    }

    protected override Task ConfirmAsync() => CancelAsync();

    protected override Task CancelAsync() => _send(PhotoSourceEvents.Close);

    // The change closes the dialog a moment later, and a second one would close what is under it.
    private Task ChangeAsync(object change)
    {
        SetEnabled(false);
        return _send(change);
    }

    private async Task PickAsync()
    {
        SetEnabled(false);
        _error.IsOpen = false;
        await _send(PhotoSourceEvents.OpenPicker);
        try
        {
            var picker = new FileOpenPicker(Win32Interop.GetWindowIdFromWindow(_window))
            {
                SuggestedStartLocation = PickerLocationId.PicturesLibrary,
                ViewMode = PickerViewMode.Thumbnail,
            };
            foreach (var extension in PhotoFile.Extensions) picker.FileTypeFilter.Add(extension);
            if (await picker.PickSingleFileAsync() is { } picked)
            {
                _photo = await PhotoFile.PrepareAsync(picked.Path);
                // Closed meanwhile, with no one left to frame it.
                if (IsDismissed) PhotoFile.Delete(_photo);
                else await _send(PhotoSourceEvents.Pick(_photo));
                return;
            }
        }
        catch (Exception exception)
        {
            AppLog.Write($"The photo wasn't read: {exception}");
            ShowError(EditProfileMessage.PHOTO_UNREADABLE);
        }
        SetEnabled(true);
    }

    private void SetEnabled(bool isEnabled)
    {
        foreach (var option in _options.Children) ((Button)option).IsEnabled = isEnabled;
    }
}
