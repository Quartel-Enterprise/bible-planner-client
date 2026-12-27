using System.Numerics;
using BiblePlanner.App.Reader;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Episodes;
using Microsoft.UI;
using Microsoft.UI.Text;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Media;
using Microsoft.UI.Xaml.Media.Imaging;
using Windows.Foundation;
using Windows.UI;
using Windows.UI.Text;

namespace BiblePlanner.App.Episodes;

/// <summary>The episode's picture: its scenes, slowly moving and fading into each other, and the words over them.</summary>
public sealed partial class EpisodeStage : UserControl
{
    private const float Zoom = 0.12f;
    private const float PanShift = 0.04f;
    // Wide enough for a full screen, whose scenes are 1920 points at most.
    private const int DecodedWidth = 1920;
    private static readonly TimeSpan SceneFade = TimeSpan.FromMilliseconds(600);
    // The time between two frames, so the picture goes on moving until the next one comes.
    private static readonly TimeSpan FrameTime = TimeSpan.FromMilliseconds(100);
    private static readonly SolidColorBrush Accent = new(Color.FromArgb(255, 255, 215, 0));
    private static readonly SolidColorBrush Muted = new(Color.FromArgb(184, 255, 255, 255));
    private static readonly SolidColorBrush Highlight = new(Color.FromArgb(41, 255, 255, 255));

    private readonly Dictionary<string, (Image Image, StageSceneState State)> _scenes = [];
    private IReadOnlyList<StageElementState> _elements = [];
    private AppTexts _texts;

    public EpisodeStage(EpisodePlayerModel model, AppTexts texts)
    {
        (Model, _texts) = (model, texts);
        InitializeComponent();
        Model.FrameChanged += Show;
        Model.PropertyChanged += (_, change) =>
        {
            if (change.PropertyName == nameof(Model.Cover)) ShowCover();
        };
        ShowCover();
    }

    public EpisodePlayerModel Model { get; }

    public void ApplyTexts(AppTexts texts)
    {
        _texts = texts;
        DrawElements();
    }

    private void Show(PlayerFrameState frame)
    {
        foreach (var key in _scenes.Keys.Except(frame.Scenes.Select(scene => scene.Key)).ToArray())
        {
            Scenes.Children.Remove(_scenes[key].Image);
            _scenes.Remove(key);
        }
        foreach (var scene in frame.Scenes)
        {
            var image = _scenes.TryGetValue(scene.Key, out var shown) ? shown.Image : AddScene(scene);
            if (image is null) continue;
            _scenes[scene.Key] = (image, scene);
            Place(image, scene);
        }
        DrawElements(frame.Elements);
    }

    private Image? AddScene(StageSceneState scene)
    {
        if (EpisodeItem.Picture(scene.ImageUrl, DecodedWidth) is not { } source) return null;
        var image = new Image { Source = source, Stretch = Stretch.UniformToFill, Opacity = 0 };
        // Where it starts isn't a move, so what animates it comes after.
        Place(image, scene);
        image.OpacityTransition = new ScalarTransition { Duration = SceneFade };
        image.ScaleTransition = new Vector3Transition { Duration = FrameTime };
        image.TranslationTransition = new Vector3Transition { Duration = FrameTime };
        image.ImageOpened += (_, _) => image.Opacity = 1;
        Scenes.Children.Add(image);
        return image;
    }

    private void Place(Image image, StageSceneState scene)
    {
        var progress = (float)scene.Progress;
        var size = new Vector2((float)Picture.ActualWidth, (float)Picture.ActualHeight);
        var zoom = scene.Motion switch
        {
            SceneMotion.ZOOM_IN => 1 + Zoom * progress,
            SceneMotion.ZOOM_OUT => 1 + Zoom * (1 - progress),
            _ => 1 + Zoom,
        };
        image.CenterPoint = new Vector3(size / 2, 0);
        image.Scale = new Vector3(zoom, zoom, 1);
        image.Translation = scene.Motion == SceneMotion.PAN
            ? new Vector3(size.X * PanShift * (2 * progress - 1), 0, 0)
            : Vector3.Zero;
    }

    private void OnSizeChanged(object sender, SizeChangedEventArgs e)
    {
        // A scene is larger than the picture while it moves.
        Picture.Clip = new RectangleGeometry { Rect = new Rect(default, e.NewSize) };
        SubtitleText.FontSize = Math.Clamp(e.NewSize.Width / 48, 14, 28);
        foreach (var (image, state) in _scenes.Values) Place(image, state);
        DrawElements();
    }

    private void ShowCover()
    {
        var cover = Model.Cover;
        CoverPanel.Visibility = Visible.With(cover);
        // The card over the picture reads alone, without the scene's words behind it.
        Elements.Visibility = Captions.Visibility = Visible.WhenNot(cover is not null);
        if (cover is null) return;
        CoverRing.IsActive = cover.IsLoading;
        CoverRing.Visibility = Visible.When(cover.IsLoading);
        (CoverKicker.Text, CoverKicker.Visibility) = (cover.Kicker, Visible.WithText(cover.Kicker));
        (CoverTitle.Text, CoverTitle.Visibility) = (cover.Title, Visible.WithText(cover.Title));
        (CoverBody.Text, CoverBody.Visibility) = (cover.Body, Visible.WithText(cover.Body));
        (CoverAccept.Content, CoverAccept.Visibility) = (cover.Accept, Visible.WithText(cover.Accept));
        (CoverDismiss.Content, CoverDismiss.Visibility) = (cover.Dismiss, Visible.WithText(cover.Dismiss));
    }

    // All of them, for another size or language.
    private void DrawElements()
    {
        var elements = _elements;
        _elements = [];
        DrawElements(elements);
    }

    // Only the ones that changed, or a list that grows would take the focus from a reference beside it.
    private void DrawElements(IReadOnlyList<StageElementState> elements)
    {
        for (var i = 0; i < elements.Count; i++)
        {
            if (i < _elements.Count && StageElements.AreSame(_elements[i], elements[i])) continue;
            var words = CreateElement(elements[i]);
            if (i < Elements.Children.Count) Elements.Children[i] = words;
            else Elements.Children.Add(words);
        }
        while (Elements.Children.Count > elements.Count) Elements.Children.RemoveAt(Elements.Children.Count - 1);
        _elements = elements;
    }

    private StackPanel CreateElement(StageElementState element)
    {
        var words = new StackPanel { Spacing = 12 };
        // The words grow with the picture, from a small window to the full screen.
        var scale = Math.Clamp(Picture.ActualWidth / 800, 0.75, 2);
        switch (element.Kind)
        {
            case StageElementKind.Title:
                Add(element.Kicker?.ToUpper(_texts.Strings.Culture), 14 * scale, Accent);
                Add(element.Text, 28 * scale, isSerif: true);
                AddReference(words, element.Reference, scale);
                break;
            case StageElementKind.Quote:
                Add(_texts.Strings.Get("episode_player_quote", element.Text ?? ""), 22 * scale, isSerif: true, isItalic: true);
                AddReference(words, element.Reference, scale);
                break;
            case StageElementKind.Grid:
                words.Children.Add(CreateGrid(element, scale));
                break;
            case StageElementKind.List:
                Add(element.Text, 18 * scale, isSerif: true);
                foreach (var item in element.Items)
                {
                    Add(_texts.Strings.Get("episode_player_list_item", item.Text), 15 * scale);
                    Add(item.Caption, 13 * scale, Muted);
                }
                break;
            case StageElementKind.EndCard:
                Add(element.Text, 24 * scale, isSerif: true);
                Add(element.Kicker, 15 * scale, Muted);
                break;
        }
        return words;

        void Add(string? text, double size, Brush? color = null, bool isSerif = false, bool isItalic = false)
        {
            if (!string.IsNullOrEmpty(text)) words.Children.Add(CreateText(text, size, color, isSerif, isItalic));
        }
    }

    private static TextBlock CreateText(string text, double size, Brush? color = null, bool isSerif = false, bool isItalic = false)
    {
        var block = new TextBlock
        {
            Text = text,
            FontSize = size,
            Foreground = color ?? new SolidColorBrush(Colors.White),
            HorizontalAlignment = HorizontalAlignment.Center,
            HorizontalTextAlignment = TextAlignment.Center,
            TextWrapping = TextWrapping.Wrap,
        };
        if (isSerif) block.FontFamily = ReaderFonts.Title;
        if (isItalic) block.FontStyle = FontStyle.Italic;
        return block;
    }

    // Opens the reader there, in the person's own version.
    private void AddReference(StackPanel words, string? reference, double scale)
    {
        if (string.IsNullOrEmpty(reference)) return;
        var button = new HyperlinkButton
        {
            Content = reference,
            FontSize = 14 * scale,
            Foreground = Accent,
            HorizontalAlignment = HorizontalAlignment.Center,
        };
        AutomationProperties.SetName(button, _texts.Strings.Get("episode_player_open_reference", reference));
        button.Click += async (_, _) => await Model.OpenReferenceAsync(reference);
        words.Children.Add(button);
    }

    private static Grid CreateGrid(StageElementState element, double scale)
    {
        var grid = new Grid { RowSpacing = 6, ColumnSpacing = 6 };
        var hasLabels = element.Rows.Any(row => row.Label is not null);
        if (hasLabels) grid.ColumnDefinitions.Add(new ColumnDefinition { Width = new GridLength(0.6, GridUnitType.Star) });
        var columns = element.Rows.Count == 0 ? 0 : element.Rows.Max(row => row.Cells.Count);
        for (var i = 0; i < columns; i++) grid.ColumnDefinitions.Add(new ColumnDefinition());
        for (var row = 0; row < element.Rows.Count; row++)
        {
            grid.RowDefinitions.Add(new RowDefinition { Height = GridLength.Auto });
            if (element.Rows[row].Label is { } label) Place(CreateText(label, 13 * scale, Muted), row, 0);
            for (var column = 0; column < element.Rows[row].Cells.Count; column++)
            {
                var cell = element.Rows[row].Cells[column];
                var words = new StackPanel();
                if (cell.Caption is { } caption) words.Children.Add(CreateText(caption, 12 * scale, Accent));
                words.Children.Add(CreateText(cell.Text, 13 * scale));
                Place(new Border
                {
                    Padding = new Thickness(6),
                    CornerRadius = new CornerRadius(8),
                    Background = element.HighlightedColumns.Contains(column) ? Highlight : null,
                    Child = words,
                }, row, column + (hasLabels ? 1 : 0));
            }
        }
        return grid;

        void Place(FrameworkElement child, int row, int column)
        {
            Grid.SetRow(child, row);
            Grid.SetColumn(child, column);
            grid.Children.Add(child);
        }
    }

    private async void OnCoverAccept(object sender, RoutedEventArgs e) => await Model.AcceptCoverAsync();

    private async void OnCoverDismiss(object sender, RoutedEventArgs e) => await Model.DismissCoverAsync();
}
