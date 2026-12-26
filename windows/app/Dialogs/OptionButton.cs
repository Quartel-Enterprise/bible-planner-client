using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Dialogs;

/// <summary>One of the ways a dialog offers, as wide as it, with what it does under its name.</summary>
internal static class OptionButton
{
    public static Button Create(string glyph, string name, string description, Func<Task> choose)
    {
        var texts = new StackPanel { VerticalAlignment = VerticalAlignment.Center, Children = { new TextBlock { Text = name } } };
        if (description != "")
        {
            texts.Children.Add(new TextBlock
            {
                Text = description,
                Style = (Style)Application.Current.Resources["CaptionTextBlockStyle"],
                Opacity = 0.7,
                TextWrapping = TextWrapping.Wrap,
                MaxWidth = 360,
            });
        }
        var button = new Button
        {
            Padding = new Thickness(16, 12, 16, 12),
            HorizontalAlignment = HorizontalAlignment.Stretch,
            HorizontalContentAlignment = HorizontalAlignment.Left,
            Content = new StackPanel
            {
                Orientation = Orientation.Horizontal,
                Spacing = 16,
                Children = { new FontIcon { Glyph = glyph, FontSize = 20 }, texts },
            },
        };
        AutomationProperties.SetName(button, name);
        AutomationProperties.SetHelpText(button, description);
        button.Click += async (_, _) => await choose();
        return button;
    }
}
