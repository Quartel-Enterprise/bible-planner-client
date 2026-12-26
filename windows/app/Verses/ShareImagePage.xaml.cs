using BiblePlanner.Client;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Localization;
using BiblePlanner.Client.Verses;
using Microsoft.UI;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Controls.Primitives;
using Microsoft.UI.Xaml.Media;
using Microsoft.UI.Xaml.Shapes;
using Microsoft.Windows.Storage.Pickers;
using Windows.Foundation;
using Windows.Storage;
using Windows.Storage.Streams;

namespace BiblePlanner.App.Verses;

/// <summary>The passage as an image: its card, what changes it, and the ways to share and save it.</summary>
public sealed partial class ShareImagePage : UserControl, IRoutePage
{
    // From this width on, the options stand beside the card.
    private const double OptionsBesideWidth = 760;
    private static readonly TimeSpan KeptShareTime = TimeSpan.FromDays(1);

    private readonly Func<object, Task> _send;
    private readonly nint _window;
    private readonly Action<string> _showNotice;
    private readonly LeaveOnce _leave;
    private AppStrings _strings;
    private ShareImageState? _state;
    private bool _isBusy;

    public ShareImagePage(Func<object, Task> send, nint window, Action<string> showNotice, AppTexts texts)
    {
        (_send, _window, _showNotice, _strings) = (send, window, showNotice, texts.Strings);
        _leave = new LeaveOnce(send, ShareImageEvents.Dismiss, TimeProvider.System);
        InitializeComponent();
        LoadingRing.IsActive = true;
        ApplyTexts(texts);
    }

    public void ApplyTexts(AppTexts texts)
    {
        _strings = texts.Strings;
        AutomationProperties.SetName(LoadingRing, _strings.Get("windows_loading"));
        PageTitle.Text = _strings.Get("share_verse_image_title");
        FontsTitle.Text = _strings.Get("share_verse_typography");
        BackgroundsTitle.Text = _strings.Get("share_verse_background");
        AutomationProperties.SetName(Fonts, FontsTitle.Text);
        AutomationProperties.SetName(Backgrounds, BackgroundsTitle.Text);
        ShareText.Text = _strings.Get("share_verse_action");
        SaveText.Text = _strings.Get("share_verse_download");
        AutomationProperties.SetName(ShareButton, ShareText.Text);
        AutomationProperties.SetName(SaveButton, SaveText.Text);
        Backgrounds.Children.Clear();
        if (_state is { } state) Update(state);
    }

    public void Update(ShareImageState state)
    {
        _state = state;
        if (!state.IsReady) return;
        LoadingRing.IsActive = false;
        Scroller.Visibility = Visibility.Visible;
        Card.Update(state, _strings);
        AutomationProperties.SetName(Card, $"{state.Quote} {state.Reference} · {state.VersionAbbreviation}");
        StreakButton.Visibility = Visible.When(state.HasStreak);
        StreakButton.IsChecked = state.StreakDays is not null;
        StreakButton.Content = _strings.Get("share_verse_add_streak");
        ShowFonts(state);
        ShowBackgrounds(state);
    }

    public void Leave()
    {
    }

    public Task GoBackAsync() => _leave.LeaveAsync();

    private void ShowFonts(ShareImageState state)
    {
        if (Fonts.Children.Count == 0)
        {
            foreach (var font in state.Fonts)
            {
                var family = ShareCard.FontOf(font);
                var button = CreateOption(
                    new TextBlock { Text = "Aa", FontFamily = family, FontSize = 16 },
                    NameOf(font),
                    () => ShareImageEvents.SelectFont(font));
                button.Tag = font;
                Fonts.Children.Add(button);
            }
        }
        foreach (var button in Fonts.Children.Cast<ToggleButton>()) button.IsChecked = (ShareCardFont)button.Tag == state.Font;
    }

    private void ShowBackgrounds(ShareImageState state)
    {
        if (Backgrounds.Children.Count == 0)
        {
            foreach (var background in state.Backgrounds)
            {
                var swatch = new Ellipse
                {
                    Width = 24,
                    Height = 24,
                    Fill = new LinearGradientBrush
                    {
                        StartPoint = new Point(0, 0),
                        EndPoint = new Point(1, 1),
                        GradientStops =
                        {
                            new GradientStop { Color = ShareCard.ColorOf(background.Colors.Start), Offset = 0 },
                            new GradientStop { Color = ShareCard.ColorOf(background.Colors.End), Offset = 1 },
                        },
                    },
                };
                // One the shared code adds later has no name here.
                var name = _strings.GetOrNull($"windows_card_background_{background.Key.ToLowerInvariant()}") ?? background.Key;
                var button = CreateOption(swatch, name, () => ShareImageEvents.SelectBackground(background.Key));
                button.Tag = background.Key;
                Backgrounds.Children.Add(button);
            }
        }
        foreach (var button in Backgrounds.Children.Cast<ToggleButton>())
        {
            button.IsChecked = state.Backgrounds.Any(background => background.IsSelected && background.Key == (string)button.Tag);
        }
    }

    // A name of its own, the same in every language.
    private static string NameOf(ShareCardFont font) => font switch
    {
        ShareCardFont.LORA => "Lora",
        ShareCardFont.PLAYFAIR => "Playfair Display",
        ShareCardFont.DM_SERIF => "DM Serif Display",
        ShareCardFont.GARAMOND => "EB Garamond",
        ShareCardFont.CAVEAT => "Caveat",
        _ => "Montserrat",
    };

    private ToggleButton CreateOption(object content, string name, Func<object> choose)
    {
        var button = new ToggleButton { Width = 40, Height = 40, Padding = new Thickness(0), Content = content };
        AutomationProperties.SetName(button, name);
        ToolTipService.SetToolTip(button, name);
        button.Click += async (_, _) =>
        {
            // The click already flipped it; the shared state decides which one is on.
            button.IsChecked = !button.IsChecked;
            if (button.IsChecked != true) await _send(choose());
        };
        return button;
    }

    private void OnSizeChanged(object sender, SizeChangedEventArgs e)
    {
        var isBeside = e.NewSize.Width >= OptionsBesideWidth;
        Grid.SetColumn(Options, isBeside ? 1 : 0);
        Grid.SetRow(Options, isBeside ? 0 : 1);
        Grid.SetColumnSpan(Options, isBeside ? 1 : 2);
        Grid.SetColumnSpan(Preview, isBeside ? 1 : 2);
    }

    private async void OnStreakClick(object sender, RoutedEventArgs e)
    {
        StreakButton.IsChecked = _state?.StreakDays is not null;
        await _send(ShareImageEvents.ToggleStreak);
    }

    private async void OnShareClick(object sender, RoutedEventArgs e) => await RunAsync(async (state, image) =>
    {
        // As a file too: some apps take only one of the two.
        var path = System.IO.Path.Combine(CreateShareFolder(), state.FileName);
        await File.WriteAllBytesAsync(path, image);
        var file = await StorageFile.GetFileFromPathAsync(path);
        var isShared = WindowsShare.TryShow(_window, _strings.Get("share_verse_app_name"), data =>
        {
            data.SetBitmap(RandomAccessStreamReference.CreateFromFile(file));
            data.SetStorageItems(new List<IStorageItem> { file });
        });
        if (isShared) await _send(ShareImageEvents.Shared);
        else await SaveAsync(state, image);
    });

    // One per share, since the app the last image went to may still be reading it. The old ones go with the next share.
    private static string CreateShareFolder()
    {
        var shares = Directory.CreateDirectory(System.IO.Path.Combine(System.IO.Path.GetTempPath(), "BiblePlanner", "shares"));
        foreach (var old in shares.EnumerateDirectories().Where(folder => DateTime.UtcNow - folder.CreationTimeUtc > KeptShareTime))
        {
            try
            {
                old.Delete(recursive: true);
            }
            catch (Exception exception) when (exception is IOException or UnauthorizedAccessException)
            {
                AppLog.Write($"An old shared image stays: {exception.Message}");
            }
        }
        return shares.CreateSubdirectory(Guid.NewGuid().ToString("N")).FullName;
    }

    private async void OnSaveClick(object sender, RoutedEventArgs e) => await RunAsync(SaveAsync);

    private async Task SaveAsync(ShareImageState state, byte[] image)
    {
        var picker = new FileSavePicker(Win32Interop.GetWindowIdFromWindow(_window))
        {
            SuggestedStartLocation = PickerLocationId.PicturesLibrary,
            SuggestedFileName = System.IO.Path.GetFileNameWithoutExtension(state.FileName),
            DefaultFileExtension = ".png",
        };
        picker.FileTypeChoices.Add("PNG", [".png"]);
        if (await picker.PickSaveFileAsync() is not { } picked) return;
        await File.WriteAllBytesAsync(picked.Path, image);
        _showNotice(_strings.Get("share_verse_image_saved"));
        await _send(ShareImageEvents.Saved);
    }

    // One at a time, since a second click would open a second window of Windows'.
    private async Task RunAsync(Func<ShareImageState, byte[], Task> use)
    {
        if (_isBusy || _state is not { IsReady: true } state) return;
        _isBusy = true;
        try
        {
            // Only now, since finding the size a long passage fits in takes a while and the preview does it at every change.
            ImageCard.Update(state, _strings);
            ImageCard.UpdateLayout();
            await use(state, await ImageCard.RenderAsync());
        }
        catch (Exception exception)
        {
            AppLog.Write($"The image wasn't shared or saved: {exception}");
            _showNotice(_strings.Get("share_verse_image_save_failed"));
        }
        finally
        {
            _isBusy = false;
        }
    }
}
