using BiblePlanner.App.Dialogs;
using BiblePlanner.Client.Help;
using BiblePlanner.Client.Localization;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Help;

/// <summary>Takes the app to the phone: a code for its camera, and the two stores.</summary>
public sealed partial class MobileAppDialog : RouteDialog
{
    private const double CodeSize = 200;

    private readonly Func<object, Task> _send;
    private readonly QrPicture _code;
    private readonly StackPanel _scan;

    public MobileAppDialog(AppStrings strings, Func<object, Task> send)
    {
        _send = send;
        Title = strings.Get("windows_mobile_app_title");
        CloseButtonText = strings.Get("sheet_close");
        DefaultButton = ContentDialogButton.Close;
        _code = new QrPicture(CodeSize, strings.Get("windows_mobile_app_code"));
        _scan = new StackPanel
        {
            Spacing = 12,
            Visibility = Visibility.Collapsed,
            Children =
            {
                _code,
                CreateText(strings.Get("windows_mobile_app_instruction")),
            },
        };
        Content = new ScrollViewer
        {
            Content = new StackPanel
            {
                Spacing = 16,
                Children =
                {
                    CreateText(strings.Get("windows_mobile_app_description")),
                    _scan,
                    new StackPanel
                    {
                        HorizontalAlignment = HorizontalAlignment.Center,
                        Orientation = Orientation.Horizontal,
                        Spacing = 8,
                        Children = { CreateStore("Google Play", MobileStore.PLAY_STORE), CreateStore("App Store", MobileStore.APP_STORE) },
                    },
                },
            },
        };
    }

    public async void Update(MobileAppState state)
    {
        if (await _code.ShowAsync(state.QrCode)) _scan.Visibility = Visibility.Visible;
    }

    protected override Task ConfirmAsync() => CancelAsync();

    protected override Task CancelAsync() => _send(HelpEvents.Cancel);

    private static TextBlock CreateText(string text) => new() { Text = text, TextWrapping = TextWrapping.Wrap };

    private Button CreateStore(string name, MobileStore store)
    {
        var button = new Button { Content = name };
        button.Click += async (_, _) => await _send(HelpEvents.OpenStore(store));
        PassFirstFocusOver(button);
        return button;
    }
}
