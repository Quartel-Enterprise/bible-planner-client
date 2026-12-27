using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Episodes;

/// <summary>Why there is nothing on screen, with another try when that may help. Hidden while its text is empty.</summary>
public sealed partial class FailurePanel : UserControl
{
    public static readonly DependencyProperty TextProperty = DependencyProperty.Register(
        nameof(Text),
        typeof(string),
        typeof(FailurePanel),
        new PropertyMetadata(""));

    public static readonly DependencyProperty RetryTextProperty = DependencyProperty.Register(
        nameof(RetryText),
        typeof(string),
        typeof(FailurePanel),
        new PropertyMetadata(""));

    public static readonly DependencyProperty CanRetryProperty = DependencyProperty.Register(
        nameof(CanRetry),
        typeof(bool),
        typeof(FailurePanel),
        new PropertyMetadata(false));

    public FailurePanel() => InitializeComponent();

    public event Action? RetryClicked;

    public string Text { get => (string)GetValue(TextProperty); set => SetValue(TextProperty, value); }

    public string RetryText { get => (string)GetValue(RetryTextProperty); set => SetValue(RetryTextProperty, value); }

    public bool CanRetry { get => (bool)GetValue(CanRetryProperty); set => SetValue(CanRetryProperty, value); }

    private void OnRetryClick(object sender, RoutedEventArgs e) => RetryClicked?.Invoke();
}
