using BiblePlanner.Client.App;
using BiblePlanner.Client.Studies;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Studies;

/// <summary>The study of a chapter, over the reader it leads back to.</summary>
public sealed partial class ChapterStudyPage : UserControl, IRoutePage
{
    private readonly PendingStudyView _pending;

    public ChapterStudyPage(Func<object, Task> send, AppTexts texts)
    {
        Model = new ChapterStudyPageModel(send);
        InitializeComponent();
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
        var strings = texts.Strings;
        AutomationProperties.SetName(LoadingRing, strings.Get("windows_loading"));
        PageTitle.Text = strings.Get("chapter_study_title");
        SummaryTitle.Text = strings.Get("chapter_study_section_summary");
        ContextTitle.Text = strings.Get("chapter_study_section_context");
        OutlineTitle.Text = strings.Get("chapter_study_section_outline");
        PeopleTitle.Text = strings.Get("chapter_study_section_people_and_places");
        ReferencesTitle.Text = strings.Get("chapter_study_section_cross_references");
        QuestionsTitle.Text = strings.Get("chapter_study_section_reflection");
        ShareButton.Content = strings.Get("chapter_study_share");
        AskAiText.Text = strings.Get("chapter_study_chat");
        AutomationProperties.SetName(AskAiButton, AskAiText.Text);
        Disclaimer.Text = strings.Get("study_ai_disclaimer");
        _pending.ApplyTexts(strings);
        Model.UpdateTexts(texts);
    }

    public void Leave()
    {
    }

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
    }

    private async void OnSectionClick(object sender, RoutedEventArgs e) =>
        await Model.OpenSectionAsync((StudyLinkModel)((Button)sender).Tag);

    private async void OnReferenceClick(object sender, RoutedEventArgs e) =>
        await Model.OpenReferenceAsync((StudyLinkModel)((Button)sender).Tag);

    private async void OnShareClick(object sender, RoutedEventArgs e) => await Model.ShareKeyVerseAsync();

    private async void OnAskAiClick(object sender, RoutedEventArgs e) => await Model.AskAiAsync();
}
