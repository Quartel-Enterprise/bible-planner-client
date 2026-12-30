using BiblePlanner.Client.App;
using BiblePlanner.Client.Episodes;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Episodes;

/// <summary>The episode being listened to, under whichever page is in view.</summary>
public sealed partial class EpisodeBar : UserControl
{
    public EpisodeBar()
    {
        FocusWithin.WatchHiding(this, Model, nameof(Model.IsShown), () => Model.IsShown, () => FocusLost?.Invoke());
        InitializeComponent();
    }

    public EpisodeBarModel Model { get; } = new();

    /// <summary>The bar leaves with the focus in it, which would fall to the top of the window.</summary>
    public event Action? FocusLost;

    public void ApplyTexts(AppTexts texts)
    {
        var strings = texts.Strings;
        AutomationProperties.SetName(EpisodeProgress, strings.Get("episode_player_position"));
        AutomationProperties.SetName(CloseButton, strings.Get("episode_mini_player_stop"));
        ToolTipService.SetToolTip(CloseButton, strings.Get("episode_mini_player_stop"));
        // Its name is the episode, so what the button does goes after it.
        AutomationProperties.SetHelpText(OpenButton, strings.Get("episode_mini_player_open"));
        ToolTipService.SetToolTip(OpenButton, strings.Get("episode_mini_player_open"));
        Model.UpdateTexts(texts);
    }

    private async void OnOpenClick(object sender, RoutedEventArgs e) => await Model.OpenAsync();

    private async void OnPlayClick(object sender, RoutedEventArgs e) => await Model.PlayPauseAsync();

    private async void OnCloseClick(object sender, RoutedEventArgs e) => await Model.CloseAsync();
}
