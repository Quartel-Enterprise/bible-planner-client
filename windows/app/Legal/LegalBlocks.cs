using BiblePlanner.Client.Legal;
using Microsoft.UI.Text;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Automation.Peers;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Documents;

namespace BiblePlanner.App.Legal;

/// <summary>Draws the blocks of a legal text.</summary>
internal static class LegalBlocks
{
    private const double Gap = 12;

    public static FrameworkElement Create(LegalBlockState block, Action<LegalLinkState> onLink)
    {
        switch (block.Kind)
        {
            case LegalBlockKind.Section:
                return CreateTitle(block, "SubtitleTextBlockStyle", new Thickness(0, 28, 0, 0), AutomationHeadingLevel.Level2, onLink);
            case LegalBlockKind.Heading:
                return CreateTitle(block, "BodyStrongTextBlockStyle", new Thickness(0, 16, 0, 0), AutomationHeadingLevel.Level3, onLink);
            case LegalBlockKind.Bullets:
                var bullets = new StackPanel { Margin = new Thickness(0, Gap, 0, 0), Spacing = 6 };
                foreach (var line in block.Lines) bullets.Children.Add(CreateBullet(line, onLink));
                return bullets;
            case LegalBlockKind.Callout:
                return CreateCallout(block, onLink);
            case LegalBlockKind.Table:
                return CreateTable(block, onLink);
            default:
                var paragraph = CreateText(block.Text, onLink);
                paragraph.Margin = new Thickness(0, Gap, 0, 0);
                return paragraph;
        }
    }

    private static TextBlock CreateTitle(
        LegalBlockState block,
        string style,
        Thickness margin,
        AutomationHeadingLevel level,
        Action<LegalLinkState> onLink)
    {
        var title = CreateText(block.Text, onLink, style);
        title.Margin = margin;
        AutomationProperties.SetHeadingLevel(title, level);
        return title;
    }

    private static Grid CreateBullet(IReadOnlyList<LegalSpanState> line, Action<LegalLinkState> onLink)
    {
        var text = CreateText(line, onLink);
        Grid.SetColumn(text, 1);
        var dot = new TextBlock { Text = "•" };
        AutomationProperties.SetAccessibilityView(dot, AccessibilityView.Raw);
        return new Grid
        {
            ColumnSpacing = 8,
            ColumnDefinitions = { new ColumnDefinition { Width = GridLength.Auto }, new ColumnDefinition() },
            Children = { dot, text },
        };
    }

    private static Border CreateCallout(LegalBlockState block, Action<LegalLinkState> onLink)
    {
        var content = new StackPanel { Children = { CreateText(block.Text, onLink, "BodyStrongTextBlockStyle") } };
        foreach (var inner in block.Blocks) content.Children.Add(Create(inner, onLink));
        return new Border { Style = StyleOf("CardStyle"), Margin = new Thickness(0, 16, 0, 0), Child = content };
    }

    private static Border CreateTable(LegalBlockState block, Action<LegalLinkState> onLink)
    {
        var table = new Grid { ColumnSpacing = 16, RowSpacing = Gap };
        var columns = block.Rows.Select(row => row.Count).DefaultIfEmpty(0).Max();
        for (var column = 0; column < columns; column++) table.ColumnDefinitions.Add(new ColumnDefinition());
        for (var row = 0; row < block.Rows.Count; row++)
        {
            table.RowDefinitions.Add(new RowDefinition { Height = GridLength.Auto });
            for (var column = 0; column < block.Rows[row].Count; column++)
            {
                var cell = CreateText(block.Rows[row][column], onLink, row == 0 ? "BodyStrongTextBlockStyle" : "BodyTextBlockStyle");
                Grid.SetRow(cell, row);
                Grid.SetColumn(cell, column);
                table.Children.Add(cell);
            }
        }
        return new Border { Style = StyleOf("CardStyle"), Margin = new Thickness(0, 16, 0, 0), Child = table };
    }

    private static TextBlock CreateText(
        IReadOnlyList<LegalSpanState> spans,
        Action<LegalLinkState> onLink,
        string style = "BodyTextBlockStyle")
    {
        var text = new TextBlock { Style = StyleOf(style), TextWrapping = TextWrapping.Wrap, IsTextSelectionEnabled = true };
        foreach (var span in spans)
        {
            var run = new Run { Text = span.Text };
            if (span.IsBold) run.FontWeight = FontWeights.SemiBold;
            if (span.Link is not { } link)
            {
                text.Inlines.Add(run);
                continue;
            }
            var hyperlink = new Hyperlink { Inlines = { run } };
            hyperlink.Click += (_, _) => onLink(link);
            text.Inlines.Add(hyperlink);
        }
        return text;
    }

    private static Style StyleOf(string name) => (Style)Application.Current.Resources[name];
}
