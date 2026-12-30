using BiblePlanner.Client.App;
using BiblePlanner.Client.Listening;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Listening;

/// <summary>The chapter being listened to, under whichever page is in view.</summary>
public sealed partial class MiniPlayerBar : UserControl
{
    public MiniPlayerBar()
    {
        // Before the bar's own bindings hide it, or the focus would already be out of it.
        Model.PropertyChanged += (_, change) =>
        {
            if (change.PropertyName == nameof(Model.IsShown) && !Model.IsShown && FocusWithin.Find(this) is not null) FocusLost?.Invoke();
        };
        InitializeComponent();
    }

    public MiniPlayerModel Model { get; } = new();

    /// <summary>The bar leaves with the focus in it, which would fall to the top of the window.</summary>
    public event Action? FocusLost;

    public void ApplyTexts(AppTexts texts)
    {
        ToolTipService.SetToolTip(OpenButton, texts.Strings.Get("read_listening_open_player"));
        // Its name is the chapter, so what the button does goes after it.
        AutomationProperties.SetHelpText(OpenButton, texts.Strings.Get("read_listening_open_player"));
        Labels.Set(NextButton, texts.Strings.Get("read_listening_next_verse"));
        Labels.Set(CloseButton, texts.Strings.Get("read_listening_close"));
        Model.UpdateTexts(texts);
        Model.PropertyChanged -= OnModelChanged;
        Model.PropertyChanged += OnModelChanged;
        NameOpenButton();
    }

    private void OnModelChanged(object? sender, System.ComponentModel.PropertyChangedEventArgs change)
    {
        if (change.PropertyName is nameof(Model.Title) or nameof(Model.Subtitle) or nameof(Model.CanPlay)) NameOpenButton();
    }

    // Without the time left, or a screen reader would say the name again each second. Why it doesn't play stays the same.
    private void NameOpenButton() => AutomationProperties.SetName(
        OpenButton,
        Model.CanPlay ? Model.Title : $"{Model.Title}, {Model.Subtitle}");

    private async void OnOpenClick(object sender, RoutedEventArgs e) => await Model.OpenAsync();

    private async void OnActionClick(object sender, RoutedEventArgs e) => await Model.ActAsync();

    private async void OnPlayClick(object sender, RoutedEventArgs e) => await Model.PlayPauseAsync();

    private async void OnNextClick(object sender, RoutedEventArgs e) => await Model.NextVerseAsync();

    private async void OnCloseClick(object sender, RoutedEventArgs e) => await Model.CloseAsync();
}
