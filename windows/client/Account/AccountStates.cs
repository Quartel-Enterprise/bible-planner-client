namespace BiblePlanner.Client.Account;

public enum RelativeTimeKind
{
    Now,
    MinutesAgo,
    HoursAgo,
    Today,
    Yesterday,
    Tomorrow,
    DaysAgo,
    LastWeek,
    WeeksAgo,
    LastMonth,
    MonthsAgo,
    OnDate,
}

/// <param name="Count">For the kinds with an amount.</param>
/// <param name="Date">For OnDate alone.</param>
public sealed record RelativeTimeState(RelativeTimeKind Kind, int? Count, DateOnly? Date);

public enum DeviceFormFactor
{
    PHONE,
    TABLET,
    COMPUTER,
    WATCH,
    UNKNOWN,
}

/// <param name="Location">Null when it isn't known.</param>
public sealed record DeviceState(
    string Id,
    string Name,
    DeviceFormFactor FormFactor,
    bool IsCurrent,
    string? Location,
    RelativeTimeState LastActive,
    bool IsSigningOut);

public enum LoginMethod
{
    GOOGLE,
    APPLE,
    OTHER,
}

/// <summary>What isn't known is null.</summary>
public sealed record AccountInfoState(
    LoginMethod LoginMethod,
    RelativeTimeState? LastLoginDay,
    TimeOnly? LastLoginTime,
    DateOnly? CreatedOn);

/// <summary>What is still loading, or gone with the account, is null.</summary>
public sealed record AccountDetailsState(
    bool IsLoading,
    string? Name,
    string? Email,
    string? PhotoUrl,
    AccountInfoState? Info,
    IReadOnlyList<DeviceState>? Devices,
    bool IsDevicesExpanded);

public enum AccountDetailsMessage
{
    DEVICE_SIGNED_OUT,
    ACTION_ERROR,
}

public sealed record AccountDetailsAction(string Type, AccountDetailsMessage Message);

public sealed record RenameDeviceState(string Name);

public enum DeleteAccountStatus
{
    Asking,
    DeletingData,
    ClosingAccount,
    Deleted,
}

public enum PurchaseStore
{
    APP_STORE,
    PLAY_STORE,
    WEB,
}

/// <param name="Keyword">What has to be typed, null until it loads.</param>
/// <param name="Store">Where a Pro subscription is cancelled.</param>
public sealed record DeleteAccountState(
    DeleteAccountStatus Status,
    string? Keyword,
    bool IsConfirmEnabled,
    bool IsPro,
    PurchaseStore? Store);

public sealed record DeleteAccountAction(string Type)
{
    public const string Error = "error";
    public const string Deleted = "deleted";
}

public static class AccountDetailsEvents
{
    public static readonly object ToggleDevices = new { type = "toggleDevices" };
    public static readonly object Logout = new { type = "logout" };
    public static readonly object Close = new { type = "close" };

    public static object RenameDevice(string id) => new { type = "renameDevice", id };

    public static object SignOutDevice(string id) => new { type = "signOutDevice", id };
}

/// <summary>What a dialog that asks for a name sends.</summary>
public static class NameEvents
{
    public static readonly object Cancel = new { type = "cancel" };

    public static object Save(string name) => new { type = "save", name };
}

public static class DeleteAccountEvents
{
    public static readonly object Confirm = new { type = "confirm" };
    public static readonly object Cancel = new { type = "cancel" };

    public static object ChangeText(string text) => new { type = "changeText", text };
}
