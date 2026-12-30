using Microsoft.UI.Xaml;

namespace BiblePlanner.App;

/// <summary>What x:Bind calls to turn a model's values into what a control takes.</summary>
public static class Visible
{
    public static Visibility When(bool value) => value ? Visibility.Visible : Visibility.Collapsed;

    public static Visibility WithText(string? text) => When(HasText(text));

    public static bool HasText(string? text) => !string.IsNullOrEmpty(text);

    public static Visibility With(object? value) => When(value is not null);

    public static Visibility WithItems(int count) => When(count > 0);

    public static Visibility WhenNot(bool value) => When(!value);

    public static bool Not(bool value) => !value;

    public static bool IsThere(object? value) => value is not null;

    /// <summary>Undo on what is read, a check on what isn't.</summary>
    public static string ToggleGlyph(bool isRead) => isRead ? "\uE7A7" : "\uE73E";

    /// <summary>A filled check on what is read, a plain one on what can be marked.</summary>
    public static string ReadGlyph(bool isRead) => isRead ? "\uE930" : "\uE73E";

    /// <summary>Alone, with no text to say what it does: a circle to fill, and the same one with a check once it is finished.</summary>
    public static string FinishedGlyph(bool isFinished) => isFinished ? "\uE930" : "\uEA3A";

    public static string HeartGlyph(bool isFavorite) => isFavorite ? "\uEB52" : "\uEB51";

    /// <summary>Pause while a voice reads, play while it doesn't.</summary>
    public static string PlayGlyph(bool isPlaying) => isPlaying ? "\uE769" : "\uE768";

    public static TextWrapping WrapUnless(bool isOneLine) => isOneLine ? TextWrapping.NoWrap : TextWrapping.Wrap;

    /// <summary>The whole of a text that may be cut; null for none, since an empty tip would still show its box.</summary>
    public static string? TipWith(string? text) => HasText(text) ? text : null;

    /// <summary>The same for two that may be cut, each on its line.</summary>
    public static string? TipWithBoth(string first, string second) => TipWith(string.Join("\n", new[] { first, second }.Where(HasText)));

    /// <summary>Every line when expanded, or the first few.</summary>
    public static int LinesWhen(bool isExpanded) => isExpanded ? 0 : 4;

    /// <summary>
    /// Softer once it is read, and still over the 4.5:1 a text needs. Only for the text in the main color: the secondary
    /// one is this soft already, and any softer would be hard to read.
    /// </summary>
    public static double DimWhen(bool isRead) => isRead ? 0.65 : 1;

    /// <summary>For a picture or a color, which has no text to read.</summary>
    public static double FadeWhen(bool isFaded) => isFaded ? 0.6 : 1;
}
