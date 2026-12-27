using BiblePlanner.Client;
using BiblePlanner.Client.Localization;
using BiblePlanner.Client.Reader;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Reader;

/// <summary>The text's size and font and how chapters follow each other, over the reader so each change shows at once.</summary>
public sealed partial class AppearanceMenu : IRouteOverlay
{
    // The size is saved once it stops changing.
    private static readonly TimeSpan CommitDelay = TimeSpan.FromMilliseconds(400);

    private readonly AppStrings _strings;
    private readonly Func<object, Task> _send;
    private readonly Flyout _flyout;
    private readonly Slider _size;
    private readonly ComboBox _fonts;
    private readonly ToggleSwitch _vertical;
    private readonly ToggleSwitch _noteIcon;
    private readonly ToggleSwitch _ruler;
    private readonly DispatcherTimer _commit = new() { Interval = CommitDelay };
    private readonly LeaveOnce _dismiss;
    private FrameworkElement? _anchor;
    private bool _isDismissed;
    private bool _isUpdating;

    public AppearanceMenu(AppStrings strings, Func<object, Task> send)
    {
        (_strings, _send) = (strings, send);
        _dismiss = new LeaveOnce(send, AppearanceEvents.Dismiss, TimeProvider.System);
        _size = new Slider { Header = strings.Get("reader_appearance_text_size"), Width = 280 };
        _fonts = new ComboBox
        {
            Header = strings.Get("reader_appearance_font"),
            HorizontalAlignment = HorizontalAlignment.Stretch,
        };
        _vertical = CreateSwitch("reader_appearance_vertical_reading");
        _noteIcon = CreateSwitch("reader_appearance_note_icon");
        _ruler = CreateSwitch("reader_appearance_ruler");
        _flyout = new Flyout
        {
            Content = new StackPanel
            {
                Width = 280,
                Spacing = 16,
                Children =
                {
                    _size,
                    _fonts,
                    Describe(_ruler, "reader_appearance_ruler_description_wide"),
                    Describe(_vertical, "reader_appearance_vertical_reading_description"),
                    Describe(_noteIcon, "reader_appearance_note_icon_description"),
                },
            },
        };
        _size.ValueChanged += async (_, change) =>
        {
            if (_isUpdating) return;
            _commit.Stop();
            _commit.Start();
            await _send(AppearanceEvents.ChangeFontSize(change.NewValue));
        };
        _fonts.SelectionChanged += async (_, _) =>
        {
            if (!_isUpdating && _fonts.SelectedItem is ComboBoxItem { Tag: ReaderFont font })
            {
                await _send(AppearanceEvents.SelectFont(font));
            }
        };
        _vertical.Toggled += async (_, _) =>
        {
            if (!_isUpdating) await _send(AppearanceEvents.SetVerticalReading(_vertical.IsOn));
        };
        _noteIcon.Toggled += async (_, _) =>
        {
            if (!_isUpdating) await _send(AppearanceEvents.SetNoteIcon(_noteIcon.IsOn));
        };
        _ruler.Toggled += async (_, _) =>
        {
            if (!_isUpdating) await _send(AppearanceEvents.SetRuler(_ruler.IsOn));
        };
        _commit.Tick += async (_, _) => await CommitSizeAsync();
        _flyout.Closed += async (_, _) =>
        {
            if (_commit.IsEnabled) await CommitSizeAsync();
            if (!_isDismissed) await _dismiss.LeaveAsync();
        };
    }

    /// <summary>Opens it at the anchor once its first state is there, so it never shows an empty slider and list.</summary>
    public void ShowAt(FrameworkElement anchor) => _anchor = anchor;

    public bool Close()
    {
        // Closing it tells the shared code, which takes it off the stack. One already closed tells it again after a while,
        // or an entry that stayed there would hold every way back; right away, a second one would close the reader too.
        if (_flyout.IsOpen) _flyout.Hide();
        else _ = _dismiss.LeaveAsync();
        return true;
    }

    public void Dismiss()
    {
        _isDismissed = true;
        _anchor = null;
        _flyout.Hide();
    }

    public void Update(AppearanceState state)
    {
        _isUpdating = true;
        if (_fonts.Items.Count == 0)
        {
            (_size.Minimum, _size.Maximum) = (state.MinFontSize, state.MaxFontSize);
            (_size.StepFrequency, _size.SmallChange) = (state.FontSizeStep, state.FontSizeStep);
            _size.Value = state.Settings.FontSize;
            foreach (var font in state.Fonts)
            {
                _fonts.Items.Add(new ComboBoxItem
                {
                    Content = _strings.Get($"reader_appearance_font_{font.ToString().ToLowerInvariant()}"),
                    FontFamily = ReaderFonts.Of(font),
                    Tag = font,
                });
            }
        }
        // The slider leads while it moves: an answer to an earlier size must not pull it back.
        if (!_commit.IsEnabled) _size.Value = state.Settings.FontSize;
        _fonts.SelectedItem = _fonts.Items.FirstOrDefault(item => ((ComboBoxItem)item).Tag is ReaderFont font
                                                                  && font == state.Settings.Font);
        _vertical.IsOn = state.Settings.IsVerticalReadingEnabled;
        _noteIcon.IsOn = state.Settings.IsNoteIconEnabled;
        _ruler.IsOn = state.Settings.Ruler is not null;
        _isUpdating = false;
        if (_anchor is not { } anchor) return;
        _anchor = null;
        _flyout.ShowAt(anchor);
    }

    private ToggleSwitch CreateSwitch(string header) =>
        new() { Header = _strings.Get(header), OnContent = "", OffContent = "" };

    private StackPanel Describe(ToggleSwitch toggle, string name)
    {
        var description = _strings.Get(name);
        AutomationProperties.SetHelpText(toggle, description);
        return new StackPanel
        {
            Children =
            {
                toggle,
                new TextBlock
                {
                    Text = description,
                    Style = (Style)Application.Current.Resources["CaptionTextBlockStyle"],
                    Opacity = 0.7,
                    TextWrapping = TextWrapping.Wrap,
                },
            },
        };
    }

    private Task CommitSizeAsync()
    {
        _commit.Stop();
        return _send(AppearanceEvents.CommitFontSize(_size.Value));
    }
}
