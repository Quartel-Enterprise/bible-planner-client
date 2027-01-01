using BiblePlanner.Client.Localization;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Help;

/// <summary>Where a message to support goes, with a button that copies it.</summary>
public sealed partial class SupportAddress : Grid
{
    private readonly AppStrings _strings;
    private readonly TextBlock _to = new()
    {
        IsTextSelectionEnabled = true,
        TextWrapping = TextWrapping.Wrap,
        VerticalAlignment = VerticalAlignment.Center,
    };

    public SupportAddress(AppStrings strings, Func<Task> onCopy)
    {
        _strings = strings;
        var copy = strings.Get("contact_support_copy_email");
        var button = CopyButton = new Button
        {
            Style = (Style)Application.Current.Resources["RowButtonStyle"],
            Content = new FontIcon { FontSize = 16, Glyph = "\uE8C8" },
        };
        AutomationProperties.SetName(button, copy);
        ToolTipService.SetToolTip(button, copy);
        button.Click += async (_, _) => await onCopy();
        ColumnSpacing = 8;
        ColumnDefinitions.Add(new ColumnDefinition { Width = GridLength.Auto });
        ColumnDefinitions.Add(new ColumnDefinition { Width = GridLength.Auto });
        SetColumn(button, 1);
        Children.Add(_to);
        Children.Add(button);
    }

    /// <summary>Copies it. Its tooltip covers what is above it when it gets the focus.</summary>
    public Button CopyButton { get; }

    /// <param name="label">The name of what to call the address, when a message can go elsewhere too.</param>
    public void Show(string email, string label = "contact_support_email_to_label") => _to.Text = $"{_strings.Get(label)}: {email}";
}
