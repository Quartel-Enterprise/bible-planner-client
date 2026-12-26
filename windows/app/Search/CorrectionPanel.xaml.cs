using BiblePlanner.Client.Search;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Search;

/// <summary>Says a search was read as another name, with the other names as close as buttons.</summary>
public sealed partial class CorrectionPanel : UserControl
{
    public static readonly DependencyProperty TextProperty = DependencyProperty.Register(
        nameof(Text),
        typeof(string),
        typeof(CorrectionPanel),
        new PropertyMetadata(""));

    public static readonly DependencyProperty LabelProperty = DependencyProperty.Register(
        nameof(Label),
        typeof(string),
        typeof(CorrectionPanel),
        new PropertyMetadata(""));

    public static readonly DependencyProperty SuggestionsProperty = DependencyProperty.Register(
        nameof(Suggestions),
        typeof(IReadOnlyList<SearchSuggestionState>),
        typeof(CorrectionPanel),
        new PropertyMetadata(Array.Empty<SearchSuggestionState>()));

    public CorrectionPanel() => InitializeComponent();

    public event Action<SearchSuggestionState>? Picked;

    /// <summary>The panel is hidden while it is empty.</summary>
    public string Text { get => (string)GetValue(TextProperty); set => SetValue(TextProperty, value); }

    public string Label { get => (string)GetValue(LabelProperty); set => SetValue(LabelProperty, value); }

    public IReadOnlyList<SearchSuggestionState> Suggestions
    {
        get => (IReadOnlyList<SearchSuggestionState>)GetValue(SuggestionsProperty);
        set => SetValue(SuggestionsProperty, value);
    }

    private void OnSuggestionClick(object sender, RoutedEventArgs e)
    {
        if (sender is Button { Tag: SearchSuggestionState suggestion }) Picked?.Invoke(suggestion);
    }
}
