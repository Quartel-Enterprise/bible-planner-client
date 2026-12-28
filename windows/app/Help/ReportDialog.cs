using BiblePlanner.App.Dialogs;
using BiblePlanner.Client.Help;
using BiblePlanner.Client.Localization;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Automation.Peers;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Help;

/// <summary>Reports what the AI wrote to support, by email. It stays for who has no email app to copy the address.</summary>
public sealed partial class ReportDialog : RouteDialog
{
    private readonly AppStrings _strings;
    private readonly AiReport _report;
    private readonly Action<AiReport, AiReportStep> _tell;
    private readonly Func<Task> _close;
    private readonly TextBlock _message = new() { TextWrapping = TextWrapping.Wrap, Visibility = Visibility.Collapsed };

    public ReportDialog(AppStrings strings, AiReport report, Action<AiReport, AiReportStep> tell, Func<Task> close)
    {
        (_strings, _report, _tell, _close) = (strings, report, tell, close);
        Title = strings.Get("windows_report_title");
        PrimaryButtonText = strings.Get("contact_support_open_email");
        CloseButtonText = strings.Get("sheet_close");
        DefaultButton = ContentDialogButton.Primary;
        AutomationProperties.SetLiveSetting(_message, AutomationLiveSetting.Polite);
        var address = new SupportAddress(strings, CopyAsync);
        address.Show(report.Address);
        Content = new StackPanel
        {
            Spacing = 12,
            Children =
            {
                new TextBlock { Text = strings.Get("windows_report_description"), TextWrapping = TextWrapping.Wrap },
                address,
                _message,
            },
        };
    }

    /// <summary>Opens one among a page's own dialogs, unless it is open already.</summary>
    public static void Open(PageDialogs own, AppStrings strings, AiReport report, Action<AiReport, AiReportStep> tell) =>
        own.Show(PageDialog.Report, () =>
        {
            tell(report, AiReportStep.Clicked);
            return new ReportDialog(strings, report, tell, () => own.CloseThenAsync(PageDialog.Report));
        });

    protected override async Task ConfirmAsync()
    {
        if (await Browser.WriteEmailAsync(_report.Url))
        {
            _tell(_report, AiReportStep.EmailOpened);
            await _close();
            return;
        }
        Say("contact_support_no_email_app");
        AskAgain();
    }

    protected override Task CancelAsync()
    {
        _tell(_report, AiReportStep.Dismissed);
        return _close();
    }

    private Task CopyAsync()
    {
        if (!Copying.TryCopy(_report.Address)) return Task.CompletedTask;
        _tell(_report, AiReportStep.EmailCopied);
        Say("contact_support_email_copied");
        return Task.CompletedTask;
    }

    private void Say(string name)
    {
        _message.Text = _strings.Get(name);
        _message.Visibility = Visibility.Visible;
    }
}
