using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Dialogs;

/// <summary>Asks for a name, starting from the one there is.</summary>
public sealed partial class NameDialog : RouteDialog
{
    private readonly Func<string, Task> _onSave;
    private readonly Func<Task> _onCancel;
    private readonly TextBox _name = new();

    /// <param name="longest">How many letters it takes, 0 for any.</param>
    public NameDialog(
        string title,
        string message,
        string label,
        string save,
        string cancel,
        Func<string, Task> onSave,
        Func<Task> onCancel,
        int longest = 0)
    {
        (_onSave, _onCancel) = (onSave, onCancel);
        _name.MaxLength = longest;
        Title = title;
        PrimaryButtonText = save;
        CloseButtonText = cancel;
        DefaultButton = ContentDialogButton.Primary;
        _name.PlaceholderText = label;
        AutomationProperties.SetName(_name, label);
        _name.TextChanged += (_, _) => IsPrimaryButtonEnabled = !string.IsNullOrWhiteSpace(_name.Text);
        IsPrimaryButtonEnabled = false;
        Content = new StackPanel
        {
            Spacing = 12,
            Children =
            {
                new TextBlock { Text = message, TextWrapping = TextWrapping.Wrap, Visibility = Visible.WithText(message) },
                _name,
            },
        };
        Opened += (_, _) =>
        {
            _name.Focus(FocusState.Programmatic);
            _name.SelectAll();
        };
    }

    /// <summary>Only before it shows: a later state must not replace what is being typed.</summary>
    public void Start(string name) => _name.Text = name;

    protected override Task ConfirmAsync() => _onSave(_name.Text);

    protected override Task CancelAsync() => _onCancel();
}
