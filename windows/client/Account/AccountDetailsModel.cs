using System.Collections.ObjectModel;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Localization;

namespace BiblePlanner.Client.Account;

/// <summary>The account's page: draws nothing, only turns the shared state into what the page binds to.</summary>
public sealed class AccountDetailsModel(Func<object, Task> send) : Observable
{
    private readonly LeaveOnce _leave = new(send, AccountDetailsEvents.Close, TimeProvider.System);
    private AccountDetailsState? _state;
    private AppTexts? _texts;
    private string _name = "";
    private string _title = "";
    private string _email = "";
    private string? _photoUrl;
    private string _loginMethod = "";
    private string _lastLogin = "";
    private string _createdOn = "";
    private string _deviceCount = "";
    private bool _hasInfo;
    private bool _isLoading = true;
    private bool _isDevicesExpanded;
    private bool _isExpansionWanted;
    private bool _isExpansionPending;

    public ObservableCollection<DeviceModel> Devices { get; } = [];

    /// <summary>Whose initials stand for a missing photo.</summary>
    public string Name { get => _name; private set => Set(ref _name, value); }

    /// <summary>The name, or the email of an account without one.</summary>
    public string Title { get => _title; private set => Set(ref _title, value); }

    public string Email { get => _email; private set => Set(ref _email, value); }
    public string? PhotoUrl { get => _photoUrl; private set => Set(ref _photoUrl, value); }
    public string LoginMethod { get => _loginMethod; private set => Set(ref _loginMethod, value); }
    public string LastLogin { get => _lastLogin; private set => Set(ref _lastLogin, value); }
    public string CreatedOn { get => _createdOn; private set => Set(ref _createdOn, value); }
    public string DeviceCount { get => _deviceCount; private set => Set(ref _deviceCount, value); }
    public bool HasInfo { get => _hasInfo; private set => Set(ref _hasInfo, value); }
    public bool IsLoading { get => _isLoading; private set => Set(ref _isLoading, value); }
    public bool IsDevicesExpanded { get => _isDevicesExpanded; private set => Set(ref _isDevicesExpanded, value); }

    public void UpdateTexts(AppTexts texts)
    {
        _texts = texts;
        Draw();
    }

    public void Update(AccountDetailsState state)
    {
        _state = state;
        Draw();
    }

    /// <summary>Tells what the person asked for, once: the state that answers may come after they changed their mind.</summary>
    public Task SetDevicesExpandedAsync(bool isExpanded)
    {
        if (isExpanded == _isExpansionWanted) return Task.CompletedTask;
        _isExpansionWanted = isExpanded;
        _isExpansionPending = true;
        return send(AccountDetailsEvents.ToggleDevices);
    }

    public Task RenameAsync(DeviceModel device) => send(AccountDetailsEvents.RenameDevice(device.Id));

    public Task SignOutAsync(DeviceModel device) => send(AccountDetailsEvents.SignOutDevice(device.Id));

    public Task LogoutAsync() => send(AccountDetailsEvents.Logout);

    public Task GoBackAsync() => _leave.LeaveAsync();

    public static AppNotice NoticeOf(AccountDetailsMessage message, AppStrings strings) =>
        message == AccountDetailsMessage.DEVICE_SIGNED_OUT
            ? AppNotice.Success(strings.Get("account_details_device_signed_out"))
            : AppNotice.Error(strings.Get("account_details_action_error"));

    private void Draw()
    {
        if (_state is not { } state || _texts is not { } texts) return;
        var strings = texts.Strings;
        Name = state.Name ?? "";
        Title = state.Name ?? state.Email ?? "";
        Email = state.Name is null ? "" : state.Email ?? "";
        PhotoUrl = state.PhotoUrl;
        HasInfo = state.Info is not null;
        IsLoading = state.IsLoading;
        if (state.Info is { } info)
        {
            var unknown = strings.Get("account_details_value_unknown");
            LoginMethod = strings.Get($"account_details_login_{info.LoginMethod.ToString().ToLowerInvariant()}");
            LastLogin = info is { LastLoginDay: { } day, LastLoginTime: { } time }
                ? $"{RelativeTimeTexts.Of(day, texts)}, {time.ToString("t", strings.Culture)}"
                : unknown;
            CreatedOn = info.CreatedOn is { } createdOn ? texts.DateWithYear(createdOn) : unknown;
        }
        // An answer to an earlier toggle must not undo the last one.
        if (!_isExpansionPending || state.IsDevicesExpanded == _isExpansionWanted)
        {
            _isExpansionPending = false;
            IsDevicesExpanded = _isExpansionWanted = state.IsDevicesExpanded;
        }
        DeviceCount = state.Devices is { } known ? strings.GetPlural("account_details_devices_active", known.Count) : "";
        var devices = state.Devices ?? [];
        Devices.Match([.. devices.Select(device => device.Id)], device => device.Id, id => new DeviceModel(id));
        for (var i = 0; i < devices.Count; i++) Devices[i].Update(devices[i], texts);
    }
}
