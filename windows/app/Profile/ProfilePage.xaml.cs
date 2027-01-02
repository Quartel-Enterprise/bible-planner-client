using BiblePlanner.Client.App;
using BiblePlanner.Client.Localization;
using BiblePlanner.Client.Profile;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Profile;

/// <summary>The Profile tab: the account, the annotations, the preferences and the account's data.</summary>
public sealed partial class ProfilePage : UserControl
{
    // The web's, whose profile splits in the same two columns.
    private const double TwoColumnWidth = 768;

    private Func<object, Task> _send = _ => Task.CompletedTask;
    private AppStrings? _strings;
    private bool? _isWide;

    public ProfilePage()
    {
        Model = new ProfileModel(screenEvent => _send(screenEvent));
        InitializeComponent();
        SizeChanged += (_, size) => ApplyLayout(size.NewSize.Width >= TwoColumnWidth);
        Model.PropertyChanged += (_, change) =>
        {
            if (change.PropertyName == nameof(Model.PhotoUrl)) PhotoLoader.Show(Picture, Model.PhotoUrl);
        };
    }

    public ProfileModel Model { get; }

    /// <summary>What the page says once, such as that there is no progress to delete.</summary>
    public event Action<AppNotice>? Notified;

    /// <summary>Points the page at an open screen of the shared code, again after a restart.</summary>
    public ProfileModel Connect(Func<object, Task> send)
    {
        _send = send;
        Model.Reset();
        return Model;
    }

    public void ApplyTexts(AppTexts texts)
    {
        var strings = _strings = texts.Strings;
        AutomationProperties.SetName(LoadingRing, strings.Get("windows_loading"));
        PageTitle.Text = strings.Get("main_profile");
        LoginButton.Content = strings.Get("profile_login_card_button");
        LogoutRow.Title = strings.Get("profile_logout_button");
        EditButton.Content = strings.Get("profile_edit_profile_action");
        Labels.Set(PhotoButton, strings.Get("edit_profile_photo_title"));
        DeleteAccountRow.Title = strings.Get("profile_delete_account_option");
        DeleteAccountRow.Subtitle = strings.Get("profile_delete_account_option_subtitle");
        ProRow.Title = $"{strings.Get("profile_become_pro_part_1")} {strings.Get("profile_become_pro_part_2")}";
        ProRow.Subtitle = strings.Get("profile_become_pro_subtitle");
        SubscriptionRow.Title = strings.Get("profile_you_re_pro");
        SubscriptionRow.Subtitle = strings.Get("profile_pro_description_simple");
        DonateRow.Title = strings.Get("profile_donate_option");
        DonateRow.Subtitle = strings.Get("profile_donate_subtitle");
        AnnotationsRow.Title = strings.Get("profile_annotations_option");
        PreferencesTitle.Text = strings.Get("profile_preferences");
        ThemeRow.Title = strings.Get("profile_theme_option");
        ReadingReminderRow.Title = strings.Get("profile_reading_reminder_option");
        StudySuggestionRow.Title = strings.Get("profile_study_suggestion_option");
        LanguageRow.Title = strings.Get("profile_app_language_option");
        BibleVersionRow.Title = strings.Get("profile_bible_version_option");
        StartDateRow.Title = strings.Get("profile_start_date");
        DataTitle.Text = strings.Get("profile_account_data_section");
        DeleteProgressRow.Title = strings.Get("profile_delete_progress_option");
        DeleteProgressRow.Subtitle = strings.Get("profile_delete_progress_option_subtitle");
        WatchRow.Title = strings.Get("profile_connect_watch_option");
        SupportTitle.Text = strings.Get("profile_support_comments_section");
        ConnectionRow.Title = strings.Get("profile_connection_option");
        SupportRow.Title = strings.Get("profile_contact_support_option");
        RateAppRow.Title = strings.Get("profile_rate_app_option");
        ReleaseNotesRow.Title = strings.Get("profile_release_notes_option");
        ReleaseNotesRow.Subtitle = strings.Get("profile_release_notes_subtitle");
        UpdateRow.Title = strings.Get("profile_check_for_updates_option");
        MobileAppRow.Title = strings.Get("windows_mobile_app_option");
        MobileAppRow.Subtitle = strings.Get("windows_mobile_app_platforms");
        SocialTitle.Text = strings.Get("profile_social_section");
        InstagramRow.Title = strings.Get("profile_instagram");
        PrivacyButton.Content = strings.Get("profile_privacy_policy");
        TermsButton.Content = strings.Get("profile_terms_of_service");
        Model.UpdateTexts(texts);
    }

    private void ApplyLayout(bool isWide)
    {
        // Each step of a resize changes the size, and setting these again would lay the page out again for nothing.
        if (_isWide == isWide) return;
        _isWide = isWide;
        SecondColumn.Width = isWide ? new GridLength(1, GridUnitType.Star) : new GridLength(0);
        Columns.ColumnSpacing = isWide ? 24 : 0;
        Columns.Margin = new Thickness(0, isWide ? 8 : 0, 0, 0);
        Grid.SetColumn(SecondSections, isWide ? 1 : 0);
        Grid.SetRow(SecondSections, isWide ? 0 : 1);
        // Its first title needs no gap over it at the top of a column.
        SupportTitle.Margin = new Thickness(0, isWide ? 0 : 16, 0, 0);
    }

    public async void Handle(ProfileAction action)
    {
        if (action.Url is { } url) await Browser.OpenAsync(url);
        if (action.Notice is { } notice && _strings is { } strings) Notified?.Invoke(ProfileModel.NoticeOf(notice, strings));
    }

    private async void OnOpened(ProfileItem item) => await Model.OpenAsync(item);

    private async void OnLoginClick(object sender, RoutedEventArgs e) => await Model.LoginAsync();

    private async void OnAccountClick(object sender, RoutedEventArgs e) => await Model.OpenAccountAsync();

    private async void OnPhotoClick(object sender, RoutedEventArgs e) => await Model.OpenPhotoAsync();

    private async void OnEditClick(object sender, RoutedEventArgs e) => await Model.EditAsync();

    private async void OnLogoutOpened(ProfileItem item) => await Model.LogoutAsync();

    private async void OnSubscriptionOpened(ProfileItem item) => await Model.OpenSubscriptionAsync();

    private async void OnPrivacyClick(object sender, RoutedEventArgs e) => await Model.OpenAsync(ProfileItem.Privacy);

    private async void OnTermsClick(object sender, RoutedEventArgs e) => await Model.OpenAsync(ProfileItem.Terms);
}
