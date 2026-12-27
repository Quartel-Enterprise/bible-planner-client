using BiblePlanner.App.Reader;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Verses;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Input;
using Microsoft.UI.Xaml.Media;

namespace BiblePlanner.App.Verses;

/// <summary>What to do with the selected verses. It stands beside the text, so more of them can be picked meanwhile.</summary>
public sealed partial class VersePanel : UserControl
{
    private readonly Action<string> _copy;
    private readonly Action _close;

    /// <param name="copy">Puts a text on the clipboard.</param>
    /// <param name="close">Leaves the selection, unless something over it has to be answered first.</param>
    public VersePanel(Func<object, Task> send, AppTexts texts, Action<string> copy, Action close)
    {
        (_copy, _close) = (copy, close);
        Model = new VerseSelectionModel(send);
        InitializeComponent();
        ApplyTexts(texts);
        Sliders.Changed += async color => await Model.Picker.ChangeColorAsync(color);
        Model.Picker.PropertyChanged += (_, change) =>
        {
            if (change.PropertyName is nameof(ColorPickerModel.IsOpen)) OnPickerToggled();
            if (change.PropertyName is nameof(ColorPickerModel.Color)) DrawSliders();
            if (change.PropertyName is nameof(ColorPickerModel.Code) && CodeBox.Text != Model.Picker.Code) CodeBox.Text = Model.Picker.Code;
        };
    }

    public VerseSelectionModel Model { get; }

    public static SolidColorBrush Swatch(HighlightColor color) => VerseInk.BrushOf(color);

    public static SolidColorBrush PickedSwatch(PickedColor color) => VerseInk.BrushOf(color.Color);

    public static double SwatchOpacity(bool isLocked) => isLocked ? 0.4 : 1;

    /// <summary>A locked one shows its lock instead, as on Android.</summary>
    public static Visibility CheckVisibility(bool isActive, bool isLocked) => Visible.When(isActive && !isLocked);

    public static string PickerGlyph(bool isLocked) => isLocked ? "\uE72E" : "\uE790";

    /// <summary>Filled once the verses are saved.</summary>
    public static string SaveGlyph(bool isSaved) => isSaved ? "\uE735" : "\uE734";

    public void ApplyTexts(AppTexts texts)
    {
        var strings = texts.Strings;
        var close = strings.Get("verse_selection_close");
        AutomationProperties.SetName(CloseButton, close);
        ToolTipService.SetToolTip(CloseButton, close);
        ShareText.Text = strings.Get("verse_selection_share");
        AutomationProperties.SetName(ShareButton, ShareText.Text);
        CopyText.Text = strings.Get("verse_selection_copy");
        AutomationProperties.SetName(CopyButton, CopyText.Text);
        PickerText.Text = strings.Get("verse_selection_custom_color");
        CodeBox.Header = strings.Get("verse_selection_color_code");
        ApplyButton.Content = strings.Get("verse_selection_apply_color");
        CancelButton.Content = strings.Get("verse_selection_cancel");
        Sliders.ApplyTexts(strings);
        Model.UpdateTexts(texts);
    }

    public void Handle(VerseSelectionAction action)
    {
        if (action.Type == "copy") _copy(action.Text);
    }

    private async void OnColorClick(object sender, RoutedEventArgs e)
    {
        if (sender is Button { Tag: HighlightItem color }) await Model.HighlightAsync(color);
    }

    // The right button, a long press and the keyboard's menu key.
    private async void OnColorContextRequested(UIElement sender, ContextRequestedEventArgs args)
    {
        if (sender is not Button { Tag: HighlightItem { IsCustom: true } color }) return;
        args.Handled = true;
        await Model.RemoveAsync(color);
    }

    // The one that had the focus leaves, and it would fall to the top of the window.
    private void OnPickerToggled()
    {
        if (Model.Picker.IsOpen) DispatcherQueue.TryEnqueue(() => Sliders.Focus(FocusState.Programmatic));
        else if (FocusWithin.Find(this) is not null) DispatcherQueue.TryEnqueue(() => PickerButton.Focus(FocusState.Programmatic));
    }

    private void DrawSliders() =>
        Sliders.Draw(Model.Picker.Color, Model.Picker.LowestLightness, Model.Picker.HighestLightness);

    private async void OnPickerClick(object sender, RoutedEventArgs e) => await Model.OpenPickerAsync();

    private async void OnCodeChanged(object sender, TextChangedEventArgs e) => await Model.Picker.ChangeCodeAsync(CodeBox.Text);

    private async void OnApplyClick(object sender, RoutedEventArgs e) => await Model.Picker.ApplyAsync();

    private async void OnCancelClick(object sender, RoutedEventArgs e) => await Model.Picker.CancelAsync();

    private void OnCloseClick(object sender, RoutedEventArgs e) => _close();

    private async void OnWholeVersesClick(object sender, RoutedEventArgs e) => await Model.SelectWholeVersesAsync();

    private async void OnSaveClick(object sender, RoutedEventArgs e) => await Model.ToggleSavedAsync();

    private async void OnNoteClick(object sender, RoutedEventArgs e) => await Model.OpenNoteAsync();

    private async void OnShareClick(object sender, RoutedEventArgs e) => await Model.ShareAsync();

    private async void OnCopyClick(object sender, RoutedEventArgs e) => await Model.CopyAsync();
}
