using BiblePlanner.App.Dialogs;
using BiblePlanner.Client.Episodes;
using BiblePlanner.Client.Localization;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Episodes;

/// <summary>Every episode on this PC, of any series, each to remove, or all of them.</summary>
public sealed partial class DownloadsDialog : RouteDialog
{
    // Long enough for a file to go.
    private static readonly TimeSpan RetryDelay = TimeSpan.FromSeconds(3);
    private readonly SeriesPageModel _model;
    private readonly AppStrings _strings;
    private readonly Func<Task> _onRemoveAll;
    private readonly Func<Task> _onClose;
    private readonly TextBlock _total = new() { TextWrapping = TextWrapping.Wrap };
    private readonly StackPanel _rows = new() { Spacing = 8 };
    private readonly List<(DownloadedEpisodeRow Row, Grid View, Button Remove)> _shown = [];

    public DownloadsDialog(SeriesPageModel model, AppStrings strings, Func<Task> onRemoveAll, Func<Task> onClose)
    {
        (_model, _strings, _onRemoveAll, _onClose) = (model, strings, onRemoveAll, onClose);
        Title = strings.Get("episodes_downloads");
        CloseButtonText = strings.Get("episodes_close");
        DefaultButton = ContentDialogButton.Close;
        _rows.Children.Add(_total);
        Content = new ScrollViewer { Content = _rows, MinWidth = 320, Padding = new Thickness(0, 0, 16, 0) };
        Update();
    }

    /// <summary>Takes out what is gone and adds what came, while it is open: the rows that stay keep the focus.</summary>
    public void Update()
    {
        var hasDownloads = _model.Downloads.Count > 0;
        _total.Text = hasDownloads ? _model.DownloadsTotal : _strings.Get("episodes_downloads_empty");
        PrimaryButtonText = hasDownloads ? _strings.Get("episodes_downloads_remove_all") : "";
        for (var i = _shown.Count - 1; i >= 0; i--)
        {
            if (_model.Downloads.Contains(_shown[i].Row)) continue;
            _rows.Children.Remove(_shown[i].View);
            _shown.RemoveAt(i);
        }
        for (var i = 0; i < _model.Downloads.Count; i++)
        {
            var row = _model.Downloads[i];
            if (i < _shown.Count && _shown[i].Row == row) continue;
            // One that moved is moved, not shown twice.
            var moved = _shown.FindIndex(i, shown => shown.Row == row);
            var entry = moved >= 0 ? _shown[moved] : CreateEntry(row);
            if (moved >= 0)
            {
                _shown.RemoveAt(moved);
                _rows.Children.Remove(entry.View);
            }
            // The total is the first one.
            _rows.Children.Insert(i + 1, entry.View);
            _shown.Insert(i, entry);
        }
    }

    protected override Task ConfirmAsync() => _onRemoveAll();

    protected override Task CancelAsync() => _onClose();

    // On to the next one, or the one before the last, so a person can go on removing with the keyboard.
    private void MoveFocusFrom(DownloadedEpisodeRow row)
    {
        var index = _shown.FindIndex(shown => shown.Row == row);
        var next = index + 1 < _shown.Count ? index + 1 : index - 1;
        if (next >= 0) _shown[next].Remove.Focus(FocusState.Programmatic);
    }

    private (DownloadedEpisodeRow Row, Grid View, Button Remove) CreateEntry(DownloadedEpisodeRow row)
    {
        var grid = new Grid { ColumnSpacing = 12 };
        grid.ColumnDefinitions.Add(new ColumnDefinition());
        grid.ColumnDefinitions.Add(new ColumnDefinition { Width = GridLength.Auto });
        grid.Children.Add(new StackPanel
        {
            VerticalAlignment = VerticalAlignment.Center,
            Children =
            {
                new TextBlock { Text = row.Name, TextWrapping = TextWrapping.Wrap },
                new TextBlock
                {
                    Text = row.Details,
                    Style = (Style)Application.Current.Resources["CaptionTextBlockStyle"],
                    Opacity = 0.7,
                },
            },
        });
        var remove = new Button
        {
            Content = new FontIcon { FontSize = 14, Glyph = "\uE74D" },
            Style = (Style)Application.Current.Resources["RowButtonStyle"],
        };
        Labels.Set(remove, row.RemoveName);
        PassFirstFocusOver(remove);
        remove.Click += async (_, _) =>
        {
            MoveFocusFrom(row);
            // Once: the row goes when the shared code says it is gone, and one that is still here wasn't removed.
            remove.IsEnabled = false;
            await _model.DeleteListedDownloadAsync(row);
            await Task.Delay(RetryDelay);
            remove.IsEnabled = true;
        };
        Grid.SetColumn(remove, 1);
        grid.Children.Add(remove);
        return (row, grid, remove);
    }
}
