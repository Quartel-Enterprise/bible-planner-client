using BiblePlanner.Client.App;
using BiblePlanner.Client.Connection;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Automation.Peers;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Connection;

/// <summary>One page for what kept a page from loading: the drawing, what happened and what solves it. Hidden without one.</summary>
public sealed partial class ConnectionFailureView : UserControl
{
    public static readonly DependencyProperty FailureProperty = DependencyProperty.Register(
        nameof(Failure),
        typeof(object),
        typeof(ConnectionFailureView),
        new PropertyMetadata(null, (sender, _) => ((ConnectionFailureView)sender).Draw()));

    private readonly ConnectionAnimation _animation = new();
    private readonly TextBlock _title = Centered("SubtitleTextBlockStyle");
    private readonly TextBlock _message = Centered("SecondaryTextStyle");
    private readonly Button _button = new()
    {
        HorizontalAlignment = HorizontalAlignment.Center,
        Style = (Style)Application.Current.Resources["AccentButtonStyle"],
        Margin = new Thickness(0, 4, 0, 0),
        MinWidth = 220,
    };
    private readonly HyperlinkButton _explain = new() { HorizontalAlignment = HorizontalAlignment.Center };
    private readonly HyperlinkButton _readDownloaded = new() { HorizontalAlignment = HorizontalAlignment.Center };
    private readonly TextBlock _autoRetry = Centered("SecondaryTextStyle");
    private readonly HyperlinkButton _retryNow = new() { HorizontalAlignment = HorizontalAlignment.Center };
    private readonly FailurePresence _presence;

    public ConnectionFailureView()
    {
        IsTabStop = false;
        Visibility = Visibility.Collapsed;
        AutomationProperties.SetHeadingLevel(_title, AutomationHeadingLevel.Level2);
        AutomationProperties.SetLiveSetting(_title, AutomationLiveSetting.Polite);
        _autoRetry.FontSize = 12;
        Content = new ScrollViewer
        {
            VerticalScrollBarVisibility = ScrollBarVisibility.Auto,
            Content = new Grid
            {
                Children =
                {
                    new StackPanel
                    {
                        MaxWidth = 480,
                        Padding = new Thickness(24),
                        HorizontalAlignment = HorizontalAlignment.Center,
                        VerticalAlignment = VerticalAlignment.Center,
                        Spacing = 8,
                        Children = { _animation, _title, _message, _button, _explain, _readDownloaded, _autoRetry, _retryNow },
                    },
                },
            },
        };
        _button.Click += async (_, _) => await ActAsync();
        _explain.Click += (_, _) =>
        {
            if (Failure?.Cause is { } cause) _ = Connections.Center?.OpenTroubleAsync(cause);
        };
        _readDownloaded.Click += (_, _) => ReadDownloadedRequested?.Invoke();
        _retryNow.Click += (_, _) => RetryRequested?.Invoke();
        _presence = new FailurePresence(this, () => (FixedRequested ?? RetryRequested)?.Invoke());
    }

    /// <summary>A <see cref="ConnectionFailure"/>; null hides the view.</summary>
    public ConnectionFailure? Failure
    {
        get => (ConnectionFailure?)GetValue(FailureProperty);
        set => SetValue(FailureProperty, value);
    }

    public event Action? RetryRequested;

    /// <summary>What trying again alone does, where it isn't what the button does.</summary>
    public event Action? FixedRequested;

    public event Action? ReadDownloadedRequested;

    private async Task ActAsync()
    {
        switch (Failure)
        {
            case { Button: FailureButton.Retry }:
                RetryRequested?.Invoke();
                break;
            case { Button: FailureButton.Fix, Cause: { } cause }:
                await Browser.OpenAsync(ConnectionTexts.FixAddress(cause)?.OriginalString);
                break;
            case { Button: FailureButton.FreeSpace }:
                await Browser.OpenAsync(OpenableAddress.StorageSettings.OriginalString);
                break;
        }
    }

    private void Draw()
    {
        var failure = Failure;
        Visibility = Visible.When(failure is not null);
        _presence.Set(
            failure?.Cause,
            failure?.IsCostly == true,
            failure?.RetriesByItself == true,
            failure?.Cause is { } cause && ConnectionTexts.IsRetriedOnReturn(cause));
        _animation.Drawing = failure?.Drawing ?? "";
        if (failure is null) return;
        _title.Text = failure.Title;
        _message.Text = failure.Message;
        _button.Content = failure.ButtonText;
        Write(_explain, failure.ExplainText);
        Write(_readDownloaded, failure.ReadDownloadedText);
        _autoRetry.Text = failure.AutoRetryText;
        _autoRetry.Visibility = Visible.WithText(failure.AutoRetryText);
        Write(_retryNow, failure.RetryNowText);
    }

    private static void Write(HyperlinkButton button, string text)
    {
        button.Content = text;
        button.Visibility = Visible.WithText(text);
    }

    private static TextBlock Centered(string style) => new()
    {
        Style = (Style)Application.Current.Resources[style],
        HorizontalAlignment = HorizontalAlignment.Center,
        HorizontalTextAlignment = TextAlignment.Center,
        TextWrapping = TextWrapping.Wrap,
    };
}
