using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Episodes;

/// <summary>
/// The picture of an episode or a series, or an icon while there is none. Over a series' one goes its animated cover, which
/// needs the page to be an <see cref="Covers.ICoverHost"/>.
/// </summary>
public sealed partial class EpisodePicture : UserControl
{
    public static readonly DependencyProperty AddressProperty = DependencyProperty.Register(
        nameof(Address),
        typeof(string),
        typeof(EpisodePicture),
        new PropertyMetadata(null));

    public static readonly DependencyProperty CoverBookProperty = DependencyProperty.Register(
        nameof(CoverBook),
        typeof(string),
        typeof(EpisodePicture),
        new PropertyMetadata(""));

    private const double NarrowPage = 640;
    private const double NarrowWidth = 112;

    public EpisodePicture() => InitializeComponent();

    public string? Address { get => (string?)GetValue(AddressProperty); set => SetValue(AddressProperty, value); }

    /// <summary>The id of the book whose series' cover moves over the picture, or empty for only the picture.</summary>
    public string CoverBook { get => (string)GetValue(CoverBookProperty); set => SetValue(CoverBookProperty, value); }

    /// <summary>Takes its widest size only in a page with room for the words beside it.</summary>
    public void Fit(double pageWidth, double widest)
    {
        Width = pageWidth < NarrowPage ? NarrowWidth : widest;
        Height = Width * 9 / 16;
    }
}
