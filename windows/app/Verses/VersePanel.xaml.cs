using BiblePlanner.App.Reader;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Verses;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;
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
    }

    public VerseSelectionModel Model { get; }

    public static SolidColorBrush Swatch(HighlightColor color) => VerseInk.BrushOf(color);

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

    private void OnCloseClick(object sender, RoutedEventArgs e) => _close();

    private async void OnWholeVersesClick(object sender, RoutedEventArgs e) => await Model.SelectWholeVersesAsync();

    private async void OnSaveClick(object sender, RoutedEventArgs e) => await Model.ToggleSavedAsync();

    private async void OnNoteClick(object sender, RoutedEventArgs e) => await Model.OpenNoteAsync();

    private async void OnShareClick(object sender, RoutedEventArgs e) => await Model.ShareAsync();

    private async void OnCopyClick(object sender, RoutedEventArgs e) => await Model.CopyAsync();
}
