using BiblePlanner.Client.Profile;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Profile;

/// <summary>A row of the profile that opens something, with what it is set to under its name.</summary>
public sealed partial class ProfileRow : UserControl
{
    public static readonly DependencyProperty TitleProperty =
        DependencyProperty.Register(nameof(Title), typeof(string), typeof(ProfileRow), new PropertyMetadata(""));

    public static readonly DependencyProperty SubtitleProperty =
        DependencyProperty.Register(nameof(Subtitle), typeof(string), typeof(ProfileRow), new PropertyMetadata(""));

    public static readonly DependencyProperty NoteProperty =
        DependencyProperty.Register(nameof(Note), typeof(string), typeof(ProfileRow), new PropertyMetadata(""));

    public static readonly DependencyProperty IsBusyProperty =
        DependencyProperty.Register(nameof(IsBusy), typeof(bool), typeof(ProfileRow), new PropertyMetadata(false));

    public ProfileRow() => InitializeComponent();

    public event Action<ProfileItem>? Opened;

    public string Title { get => (string)GetValue(TitleProperty); set => SetValue(TitleProperty, value); }
    public string Subtitle { get => (string)GetValue(SubtitleProperty); set => SetValue(SubtitleProperty, value); }

    /// <summary>A second line under the subtitle.</summary>
    public string Note { get => (string)GetValue(NoteProperty); set => SetValue(NoteProperty, value); }

    /// <summary>Whether what the row does is still going on.</summary>
    public bool IsBusy { get => (bool)GetValue(IsBusyProperty); set => SetValue(IsBusyProperty, value); }

    /// <summary>Whether what it does stays on the page, so nothing at its end says otherwise.</summary>
    public bool OpensNothing { get; set; }

    public string Glyph { get; set; } = "";

    /// <summary>In place of the glyph, when the font has none.</summary>
    public Drawing Drawing { get; set; }
    public bool IsDrawn => Drawing != Drawing.None;

    public ProfileItem Item { get; set; }

    /// <summary>Whether it opens outside the app, in the browser or in the Microsoft Store.</summary>
    public bool IsLink { get; set; }

    /// <summary>Whether the subtitle is cut to fit one line, like an email, instead of going on under it.</summary>
    public bool IsOneLine { get; set; }

    public static string FullName(string title, string subtitle, string note) =>
        string.Join(", ", new[] { title, subtitle, note }.Where(text => text != ""));

    public static string? TipOf(bool isOneLine, string subtitle) => isOneLine ? Visible.TipWith(subtitle) : null;

    public static string EndGlyph(bool isLink) => isLink ? "\uE8A7" : "\uE76C";

    private void OnClick(object sender, RoutedEventArgs e) => Opened?.Invoke(Item);
}
