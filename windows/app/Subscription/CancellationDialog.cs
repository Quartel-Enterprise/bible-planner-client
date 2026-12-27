using BiblePlanner.App.Dialogs;
using BiblePlanner.Client.Subscription;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Automation.Peers;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Subscription;

/// <summary>Asks before a subscription is canceled, with what is lost and what is kept.</summary>
public sealed partial class CancellationDialog : RouteDialog
{
    private readonly Func<Task> _keep;
    private readonly Func<Task> _cancel;
    private readonly Func<Task> _dismiss;

    /// <param name="dismiss">For leaving it without an answer.</param>
    public CancellationDialog(CancellationQuestion question, Func<Task> keep, Func<Task> cancel, Func<Task> dismiss)
    {
        (_keep, _cancel, _dismiss) = (keep, cancel, dismiss);
        Title = question.Title;
        PrimaryButtonText = question.Keep;
        SecondaryButtonText = question.Cancel;
        DefaultButton = ContentDialogButton.Primary;
        var content = new StackPanel { Spacing = 8, Children = { CreateText(question.Message) } };
        foreach (var lost in question.Lost) content.Children.Add(CreateLine("\uE711", lost));
        content.Children.Add(CreateLine("\uE73E", question.Kept));
        var note = CreateText(question.Note);
        note.Style = (Style)Application.Current.Resources["SecondaryTextStyle"];
        content.Children.Add(note);
        Content = new ScrollViewer { Content = content };
    }

    protected override Task ConfirmAsync() => _keep();

    protected override Task ChooseOtherAsync() => _cancel();

    protected override Task CancelAsync() => _dismiss();

    private static TextBlock CreateText(string text) => new() { Text = text, TextWrapping = TextWrapping.Wrap };

    private static Grid CreateLine(string glyph, string text)
    {
        var icon = new FontIcon { FontSize = 14, Glyph = glyph, VerticalAlignment = VerticalAlignment.Top, Margin = new Thickness(0, 3, 0, 0) };
        AutomationProperties.SetAccessibilityView(icon, AccessibilityView.Raw);
        var label = CreateText(text);
        Grid.SetColumn(label, 1);
        return new Grid
        {
            ColumnSpacing = 8,
            ColumnDefinitions =
            {
                new ColumnDefinition { Width = GridLength.Auto },
                new ColumnDefinition { Width = new GridLength(1, GridUnitType.Star) },
            },
            Children = { icon, label },
        };
    }
}
