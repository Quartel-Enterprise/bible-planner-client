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

    public PixQrDialog(AppStrings strings, Func<object, Task> send)
    {
        _send = send;
        Title = strings.Get("pix_qr_title");
        CloseButtonText = strings.Get("pix_qr_close");
        DefaultButton = ContentDialogButton.Close;
        _code = new QrPicture(CodeSize, strings.Get("pix_qr_description"));
        Content = new ScrollViewer
        {
            Content = new StackPanel
            {
                Spacing = 16,
                Children =
                {
                    _code,
                    new TextBlock { Text = strings.Get("pix_qr_instruction"), TextWrapping = TextWrapping.Wrap },
                },
            },
        };
    }

    public async void Update(PixQrState state) => await _code.ShowAsync(state.Picture);

    protected override Task ConfirmAsync() => CancelAsync();

    protected override Task CancelAsync() => _send(DialogEvents.Cancel);
}
