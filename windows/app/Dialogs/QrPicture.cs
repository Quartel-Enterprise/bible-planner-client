using Microsoft.UI;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Media;

namespace BiblePlanner.App.Dialogs;

/// <summary>A code for a phone's camera, white on any theme, or a camera couldn't read it.</summary>
public sealed partial class QrPicture : UserControl
{
    private readonly Image _code = new();

    /// <param name="name">What a screen reader says for it.</param>
    public QrPicture(double size, string name)
    {
        (_code.Width, _code.Height, IsTabStop) = (size, size, false);
        AutomationProperties.SetName(_code, name);
        HorizontalAlignment = HorizontalAlignment.Center;
        Content = new Border
        {
            Padding = new Thickness(12),
            Background = new SolidColorBrush(Colors.White),
            CornerRadius = new CornerRadius(8),
            Child = _code,
        };
    }

    /// <summary>Whether there is a code to show.</summary>
    /// <param name="picture">In base64, null for none.</param>
    public async Task<bool> ShowAsync(string? picture)
    {
        if (picture is null || await ImageDecoder.DecodeAsync(picture) is not { } image) return false;
        _code.Source = image;
        return true;
    }
}
