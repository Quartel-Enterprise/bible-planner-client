using BiblePlanner.App.Profile;
using BiblePlanner.Client.Account;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Localization;
using BiblePlanner.Client.Profile;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Account;

/// <summary>Who the account is, how it signs in and the devices it is signed in on.</summary>
public sealed partial class AccountDetailsPage : UserControl, IRoutePage
{
    private readonly Action<AppNotice> _showNotice;
    private AppStrings _strings;
    private MenuFlyout? _deviceMenu;

    public AccountDetailsPage(Func<object, Task> send, Action<AppNotice> showNotice, AppTexts texts)
    {
        (_showNotice, _strings) = (showNotice, texts.Strings);
        Model = new AccountDetailsModel(send);
        InitializeComponent();
        ApplyTexts(texts);
        Model.PropertyChanged += (_, change) =>
        {
            if (change.PropertyName == nameof(Model.PhotoUrl)) PhotoLoader.Show(Picture, Model.PhotoUrl);
            if (change.PropertyName == nameof(Model.IsDevicesExpanded)) DevicesExpander.IsExpanded = Model.IsDevicesExpanded;
        };
    }

    public AccountDetailsModel Model { get; }

    public static string DeviceGlyph(DeviceFormFactor formFactor) => formFactor switch
    {
        DeviceFormFactor.PHONE => "\uE8EA",
        DeviceFormFactor.TABLET => "\uE70A",
        _ => "\uE7F8",
    };

    /// <summary>Drawn, since the font has no watch.</summary>
    public static Visibility WhenDrawn(DeviceFormFactor formFactor) => BiblePlanner.App.Visible.When(formFactor == DeviceFormFactor.WATCH);

    public static Visibility WhenGlyph(DeviceFormFactor formFactor) => BiblePlanner.App.Visible.WhenNot(formFactor == DeviceFormFactor.WATCH);

    public void ApplyTexts(AppTexts texts)
    {
        _strings = texts.Strings;
        AutomationProperties.SetName(LoadingRing, _strings.Get("windows_loading"));
        PageTitle.Text = _strings.Get("account_details_title");
        LoginMethodLabel.Text = _strings.Get("account_details_login_method");
        LastLoginLabel.Text = _strings.Get("account_details_last_login");
        CreatedOnLabel.Text = _strings.Get("account_details_created_at");
        DevicesTitle.Text = _strings.Get("account_details_connected_devices");
        AutomationProperties.SetName(DevicesExpander, DevicesTitle.Text);
        LogoutRow.Title = _strings.Get("account_details_logout");
        Model.UpdateTexts(texts);
    }

    public void Handle(AccountDetailsAction action) => _showNotice(AccountDetailsModel.NoticeOf(action.Message, _strings));

    public void Leave() => _deviceMenu?.Hide();

    public Task GoBackAsync() => Model.GoBackAsync();

    private void OnMoreClick(object sender, RoutedEventArgs e)
    {
        var button = (Button)sender;
        var device = (DeviceModel)button.Tag;
        var rename = new MenuFlyoutItem
        {
            Text = _strings.Get("account_details_rename"),
            Icon = new FontIcon { Glyph = "\uE8AC" },
        };
        rename.Click += async (_, _) => await Model.RenameAsync(device);
        var signOut = new MenuFlyoutItem
        {
            Text = _strings.Get("account_details_sign_out"),
            Icon = new FontIcon { Glyph = "\uF3B1" },
        };
        signOut.Click += async (_, _) => await Model.SignOutAsync(device);
        _deviceMenu = new MenuFlyout { Items = { rename, signOut } };
        _deviceMenu.ShowAt(button);
    }

    private async void OnDevicesExpanding(Expander sender, ExpanderExpandingEventArgs args) =>
        await Model.SetDevicesExpandedAsync(true);

    private async void OnDevicesCollapsed(Expander sender, ExpanderCollapsedEventArgs args) =>
        await Model.SetDevicesExpandedAsync(false);

    private async void OnLogoutOpened(ProfileItem item) => await Model.LogoutAsync();
}
