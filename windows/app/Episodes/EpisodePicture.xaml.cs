using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Episodes;

/// <summary>The picture of an episode or a series, or an icon while there is none.</summary>
public sealed partial class EpisodePicture : UserControl
{
    public static readonly DependencyProperty AddressProperty = DependencyProperty.Register(
        nameof(Address),
        typeof(string),
        typeof(EpisodePicture),
        new PropertyMetadata(null));

    private const double NarrowPage = 640;
    private const double NarrowWidth = 112;

    public EpisodePicture() => InitializeComponent();

    public string? Address { get => (string?)GetValue(AddressProperty); set => SetValue(AddressProperty, value); }

    /// <summary>Takes its widest size only in a page with room for the words beside it.</summary>
    public void Fit(double pageWidth, double widest)
    {
        Width = pageWidth < NarrowPage ? NarrowWidth : widest;
        Height = Width * 9 / 16;
    }
}
