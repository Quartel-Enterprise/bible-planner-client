using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Books;

/// <summary>A heart, filled while the book is a favorite.</summary>
public sealed partial class FavoriteButton : UserControl
{
    public static readonly DependencyProperty IsFavoriteProperty = DependencyProperty.Register(
        nameof(IsFavorite),
        typeof(bool),
        typeof(FavoriteButton),
        new PropertyMetadata(false));

    public static readonly DependencyProperty LabelProperty = DependencyProperty.Register(
        nameof(Label),
        typeof(string),
        typeof(FavoriteButton),
        new PropertyMetadata(""));

    public FavoriteButton() => InitializeComponent();

    public event RoutedEventHandler? Click;

    public bool IsFavorite { get => (bool)GetValue(IsFavoriteProperty); set => SetValue(IsFavoriteProperty, value); }

    public string Label { get => (string)GetValue(LabelProperty); set => SetValue(LabelProperty, value); }

    private void OnClick(object sender, RoutedEventArgs e)
    {
        // The click already flipped it; the shared state decides what it shows.
        Toggle.IsChecked = IsFavorite;
        Click?.Invoke(this, e);
    }
}
