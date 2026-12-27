using BiblePlanner.App.Dialogs;
using BiblePlanner.Client.Dialogs;
using BiblePlanner.Client.Donation;
using BiblePlanner.Client.Localization;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Donation;

/// <summary>The Pix code, for a bank's app to read.</summary>
public sealed partial class PixQrDialog : RouteDialog
{
    private const double CodeSize = 232;
    private readonly Func<object, Task> _send;
    private readonly QrPicture _code;
    private readonly StackPanel _scan;

    public PixQrDialog(AppStrings strings, Func<object, Task> send)
    {
        _send = send;
        Title = strings.Get("pix_qr_title");
        CloseButtonText = strings.Get("pix_qr_close");
        DefaultButton = ContentDialogButton.Close;
        _code = new QrPicture(CodeSize, strings.Get("pix_qr_description"));
        // Only once there is a code: an empty square would ask to scan nothing.
        _scan = new StackPanel
        {
            Spacing = 16,
            Visibility = Visibility.Collapsed,
            Children =
            {
                _code,
                new TextBlock { Text = strings.Get("pix_qr_instruction"), TextWrapping = TextWrapping.Wrap },
            },
        };
        Content = new ScrollViewer { Content = _scan };
    }

    public async void Update(PixQrState state)
    {
        if (await _code.ShowAsync(state.Picture)) _scan.Visibility = Visibility.Visible;
    }

    protected override Task ConfirmAsync() => CancelAsync();

    protected override Task CancelAsync() => _send(DialogEvents.Cancel);
}
