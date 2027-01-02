using BiblePlanner.App.Dialogs;
using BiblePlanner.Client.Connection;
using BiblePlanner.Client.Localization;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Automation.Peers;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Connection;

/// <summary>What is happening, what still works, what is saved and what waits, until everything is back.</summary>
public sealed partial class ConnectionTroubleDialog : RouteDialog
{
    private readonly ConnectionTroubleModel _model = new();
    private readonly Func<object, Task> _send;
    private readonly ConnectionAnimation _animation = new(180);
    private readonly TextBlock _message = Wrapped();
    private readonly StackPanel _facts = new() { Spacing = 12 };
    private readonly Button _fix = new() { HorizontalAlignment = HorizontalAlignment.Stretch };
    private readonly Button _retry = new() { HorizontalAlignment = HorizontalAlignment.Stretch };
    private readonly TextBlock _lastAttempt = Wrapped();
    private bool _isFixOpened;
    private IReadOnlyList<TroubleFact>? _shownFacts;

    public ConnectionTroubleDialog(AppStrings strings, Func<object, Task> send)
    {
        _send = send;
        _model.UpdateTexts(strings);
        _message.HorizontalTextAlignment = TextAlignment.Center;
        _lastAttempt.HorizontalTextAlignment = TextAlignment.Center;
        _lastAttempt.Style = (Style)Application.Current.Resources["SecondaryTextStyle"];
        _lastAttempt.FontSize = 12;
        AutomationProperties.SetLiveSetting(_lastAttempt, AutomationLiveSetting.Polite);
        _fix.Style = (Style)Application.Current.Resources["AccentButtonStyle"];
        _fix.Click += async (_, _) => await send(ConnectionTroubleEvents.Fix);
        _retry.Click += async (_, _) => await send(ConnectionTroubleEvents.Retry);
        Content = new ScrollViewer
        {
            MaxHeight = 460,
            Content = new Grid
            {
                MinWidth = 360,
                Children =
                {
                    new StackPanel
                    {
                        Spacing = 12,
                        Children = { _animation, _message, _facts, _fix, _retry, _lastAttempt },
                    },
                },
            },
        };
        PassFirstFocusOver(_fix, _retry);
        // Only while it shows: one dismissed before its turn is never closed, and would stay in the event for good.
        Opened += (_, _) => Connections.Returned += OnReturned;
        Closed += (_, _) => Connections.Returned -= OnReturned;
    }

    public void Update(ConnectionTroubleState state)
    {
        _model.Update(state);
        Title = _model.Title;
        CloseButtonText = _model.CloseText;
        _message.Text = _model.Message;
        _animation.Drawing = _model.Drawing;
        _animation.Visibility = Visible.WithText(_model.Drawing);
        _fix.Content = _model.Button;
        _fix.Visibility = Visible.WithText(_model.Button);
        _retry.Content = _model.RetryText;
        _retry.Visibility = Visible.WithText(_model.RetryText);
        _retry.IsEnabled = !_model.IsRetrying;
        _lastAttempt.Text = _model.LastAttempt;
        _lastAttempt.Visibility = Visible.WithText(_model.LastAttempt);
        // The model keeps the same list while they don't change, as with each try, and a screen reader keeps its place.
        if (ReferenceEquals(_model.Facts, _shownFacts)) return;
        _shownFacts = _model.Facts;
        _facts.Children.Clear();
        foreach (var fact in _model.Facts)
        {
            var title = Wrapped();
            title.Style = (Style)Application.Current.Resources["BodyStrongTextBlockStyle"];
            title.Text = fact.Title;
            AutomationProperties.SetHeadingLevel(title, AutomationHeadingLevel.Level3);
            var text = Wrapped();
            text.Style = (Style)Application.Current.Resources["SecondaryTextStyle"];
            text.Text = fact.Text;
            _facts.Children.Add(new StackPanel { Children = { title, text } });
        }
    }

    public async Task HandleAsync(ConnectionTroubleAction action)
    {
        if (action.Type != ConnectionTroubleAction.OpenFix) return;
        _isFixOpened = await Browser.OpenAsync(ConnectionTexts.FixAddress(action.Cause)?.OriginalString);
    }

    protected override Task ConfirmAsync() => _send(ConnectionTroubleEvents.Dismiss);

    protected override Task CancelAsync() => _send(ConnectionTroubleEvents.Dismiss);

    // What the person changed in the settings or in the network's page shows once they are back.
    private void OnReturned()
    {
        if (!_isFixOpened) return;
        _isFixOpened = false;
        _ = _send(ConnectionTroubleEvents.ReturnedFromFix);
    }

    private static TextBlock Wrapped() => new() { TextWrapping = TextWrapping.Wrap };
}
