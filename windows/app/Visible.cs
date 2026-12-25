using Microsoft.UI.Xaml;

namespace BiblePlanner.App;

/// <summary>What x:Bind calls to turn a model's values into what a control takes.</summary>
public static class Visible
{
    public static Visibility When(bool value) => value ? Visibility.Visible : Visibility.Collapsed;

    public static Visibility WithText(string? text) => When(!string.IsNullOrEmpty(text));

    public static Visibility With(object? value) => When(value is not null);

    public static double DimWhen(bool isRead) => isRead ? 0.6 : 1;
}
