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

/// <summary>The study of a chapter, over the reader it leads back to.</summary>
public sealed partial class ChapterStudyPage : UserControl, IRoutePage
{
    private readonly PageDialogs _own;
    private readonly PendingStudyView _pending;
    private readonly Action<AiReport, AiReportStep> _tellReport;
    private readonly TextFocus _textFocus;
    private AppStrings _strings;

    public ChapterStudyPage(
        Func<object, Task> send,
        DialogQueue dialogs,
        Action<AiReport, AiReportStep> tellReport,
        AppTexts texts)
    {
        (_own, _tellReport, _strings) = (new PageDialogs(dialogs), tellReport, texts.Strings);
        Model = new ChapterStudyPageModel(send);
        InitializeComponent();
        _textFocus = new TextFocus(this, Scroller, TextFocusLine, () => PageTitle.Text);
        PendingHost.Content = _pending = new PendingStudyView(Model.Pending, Model.GenerateAsync, Model.RetryAsync);
        ApplyTexts(texts);
        Model.PropertyChanged += (_, change) =>
        {
            if (change.PropertyName == nameof(Model.Study)) ShowStudy();
        };
    }

    public ChapterStudyPageModel Model { get; }

    public void ApplyTexts(AppTexts texts)
    {
        _strings = texts.Strings;
        AutomationProperties.SetName(LoadingRing, _strings.Get("windows_loading"));
        PageTitle.Text = _strings.Get("chapter_study_title");
        SummaryTitle.Text = _strings.Get("chapter_study_section_summary");
        ContextTitle.Text = _strings.Get("chapter_study_section_context");
        OutlineTitle.Text = _strings.Get("chapter_study_section_outline");
        PeopleTitle.Text = _strings.Get("chapter_study_section_people_and_places");
        ReferencesTitle.Text = _strings.Get("chapter_study_section_cross_references");
        QuestionsTitle.Text = _strings.Get("chapter_study_section_reflection");
        ShareButton.Content = _strings.Get("chapter_study_share");
        AskAiText.Text = _strings.Get("chapter_study_chat");
        AutomationProperties.SetName(AskAiButton, AskAiText.Text);
        Disclaimer.Text = _strings.Get("study_ai_disclaimer");
        ReportText.Text = _strings.Get("windows_report");
        AutomationProperties.SetName(ReportButton, ReportText.Text);
        _pending.ApplyTexts(_strings);
        Model.UpdateTexts(texts);
        _textFocus.Rename();
    }

    public void Leave() => _own.Close();

    public bool FocusText() => _textFocus.TakeBack();

    public Task GoBackAsync() => Model.GoBackAsync();

    private void ShowStudy()
    {
        if (Model.Study is not { } study) return;
        Summary.Text = study.Summary;
        Context.Text = study.Context;
        Outline.ItemsSource = study.Outline;
        OutlinePanel.Visibility = Visible.WithItems(study.Outline.Count);
        People.Text = study.People;
        PeoplePanel.Visibility = Visible.WithText(study.People);
        KeyVerseTitle.Text = study.KeyVerseTitle;
        KeyVerse.Text = study.KeyVerse;
        KeyVerse.Visibility = Visible.WithText(study.KeyVerse);
        KeyVerseCaption.Text = study.KeyVerseCaption;
        KeyVersePanel.Visibility = Visible.WithText(study.KeyVerseTitle);
        References.ItemsSource = study.References;
        ReferencesPanel.Visibility = Visible.WithItems(study.References.Count);
        Questions.ItemsSource = study.Questions;
        QuestionsPanel.Visibility = Visible.WithItems(study.Questions.Count);
        _textFocus.WantOnce();
    }

    private async void OnSectionClick(object sender, RoutedEventArgs e) =>
        await Model.OpenSectionAsync((StudyLinkModel)((Button)sender).Tag);

    private async void OnReferenceClick(object sender, RoutedEventArgs e) =>
        await Model.OpenReferenceAsync((StudyLinkModel)((Button)sender).Tag);

    private async void OnShareClick(object sender, RoutedEventArgs e) => await Model.ShareKeyVerseAsync();

    private async void OnAskAiClick(object sender, RoutedEventArgs e) => await Model.AskAiAsync();

    private void OnReportClick(object sender, RoutedEventArgs e)
    {
        if (Model.Report() is { } report) ReportDialog.Open(_own, _strings, report, _tellReport);
    }
}
