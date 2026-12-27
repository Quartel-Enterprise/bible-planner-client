using BiblePlanner.App.Dialogs;
using BiblePlanner.Client.Episodes;
using BiblePlanner.Client.Localization;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Episodes;

/// <summary>What each key does in the player.</summary>
public sealed partial class ShortcutsDialog : RouteDialog
{
    private readonly Func<Task> _onClose;

    public ShortcutsDialog(IReadOnlyList<ShortcutRow> rows, AppStrings strings, Func<Task> onClose)
    {
        _onClose = onClose;
        Title = strings.Get("episode_player_shortcuts");
        CloseButtonText = strings.Get("episodes_close");
        DefaultButton = ContentDialogButton.Close;
        var grid = new Grid { ColumnSpacing = 24, RowSpacing = 8 };
        grid.ColumnDefinitions.Add(new ColumnDefinition());
        grid.ColumnDefinitions.Add(new ColumnDefinition { Width = GridLength.Auto });
        for (var i = 0; i < rows.Count; i++)
        {
            grid.RowDefinitions.Add(new RowDefinition { Height = GridLength.Auto });
            var name = new TextBlock { Text = rows[i].Name, TextWrapping = TextWrapping.Wrap };
            var keys = new TextBlock { Text = rows[i].Keys, HorizontalTextAlignment = TextAlignment.Right };
            Grid.SetRow(name, i);
            Grid.SetRow(keys, i);
            Grid.SetColumn(keys, 1);
            grid.Children.Add(name);
            grid.Children.Add(keys);
        }
        Content = new ScrollViewer { Content = grid, Padding = new Thickness(0, 0, 16, 0) };
    }

    protected override Task ConfirmAsync() => _onClose();

    protected override Task CancelAsync() => _onClose();
}
