using BiblePlanner.App.Dialogs;
using BiblePlanner.App.Help;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Help;
using BiblePlanner.Client.Localization;
using BiblePlanner.Client.Studies;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Studies;

/// <summary>The study of a day's passages: a summary, its context and questions about it.</summary>
public sealed partial class DayStudyPage : UserControl, IRoutePage
{
    private readonly Action<AppNotice> _showNotice;
    private readonly PageDialogs _own;
    private readonly PendingStudyView _pending;
    private readonly Action<AiReport, AiReportStep> _tellReport;
    private readonly TextFocus _textFocus;
    private AppStrings _strings;

    public DayStudyPage(
        Func<object, Task> send,
        DialogQueue dialogs,
        Action<AiReport, AiReportStep> tellReport,
        Action<AppNotice> showNotice,
        AppTexts texts)
    {
        (_own, _showNotice, _tellReport, _strings) = (new PageDialogs(dialogs), showNotice, tellReport, texts.Strings);
        Model = new DayStudyPageModel(send);
        InitializeComponent();
        _textFocus = new TextFocus(this, Scroller, TextFocusLine, () => PageTitle.Text);
        PendingHost.Content = _pending = new PendingStudyView(Model.Pending, Model.OpenAsync, Model.RetryAsync);
        ApplyTexts(texts);
        Model.PropertyChanged += (_, change) =>
        {
            if (change.PropertyName == nameof(Model.Study)) ShowStudy();
        };
    }

    public DayStudyPageModel Model { get; }

    public void ApplyTexts(AppTexts texts)
    {
        _strings = texts.Strings;
        AutomationProperties.SetName(LoadingRing, _strings.Get("windows_loading"));
        PageTitle.Text = _strings.Get("day_study_title");
        SummaryTab.Text = _strings.Get("day_study_tab_summary");
        ContextTab.Text = _strings.Get("day_study_tab_context");
        QuestionsTab.Text = _strings.Get("day_study_tab_questions");
        ChaptersTitle.Text = _strings.Get("day_study_summary_by_chapter");
        TakeawaysTitle.Text = _strings.Get("day_study_summary_takeaways");
        ContextTitle.Text = _strings.Get("day_study_context_title");
        QuestionsTitle.Text = _strings.Get("day_study_questions_title");
        AskAiText.Text = _strings.Get("day_study_chat_entry_title");
        AutomationProperties.SetName(AskAiButton, AskAiText.Text);
        Disclaimer.Text = _strings.Get("study_ai_disclaimer");
        ReportText.Text = _strings.Get("windows_report");
        AutomationProperties.SetName(ReportButton, ReportText.Text);
        _pending.ApplyTexts(_strings);
        Model.UpdateTexts(texts);
        _textFocus.Rename();
    }

    public async void Update(DayStudyState state) => await Model.UpdateAsync(state);

    public void Handle(StudyNotice notice)
    {
        if (notice.ToNotice(_strings) is { } shown) _showNotice(shown);
    }

    public void Leave() => _own.Close();

    public bool FocusText() => _textFocus.TakeBack();

    public Task GoBackAsync() => Model.GoBackAsync();

    private void ShowStudy()
    {
        if (Model.Study is not { } study) return;
        Overview.Text = study.Overview;
        Chapters.ItemsSource = study.Chapters;
        Takeaways.ItemsSource = study.Takeaways;
        Context.Text = study.Context;
        Facts.ItemsSource = study.Facts;
        FactsCard.Visibility = Visible.WithItems(study.Facts.Count);
        Questions.ItemsSource = study.Questions;
        Tabs.SelectedItem = SummaryTab;
        _textFocus.WantOnce();
    }

    private async void OnAskAiClick(object sender, RoutedEventArgs e) => await Model.AskAiAsync();

    private void OnTabChanged(SelectorBar sender, SelectorBarSelectionChangedEventArgs args)
    {
        SummaryPanel.Visibility = Visible.When(sender.SelectedItem == SummaryTab);
        ContextPanel.Visibility = Visible.When(sender.SelectedItem == ContextTab);
        QuestionsPanel.Visibility = Visible.When(sender.SelectedItem == QuestionsTab);
        Scroller.ChangeView(null, 0, null, disableAnimation: true);
    }

    private DayStudyTab OpenTab =>
        Tabs.SelectedItem == ContextTab ? DayStudyTab.Context
        : Tabs.SelectedItem == QuestionsTab ? DayStudyTab.Questions
        : DayStudyTab.Summary;

    private void OnReportClick(object sender, RoutedEventArgs e)
    {
        if (Model.Report(OpenTab) is { } report) ReportDialog.Open(_own, _strings, report, _tellReport);
    }
}
