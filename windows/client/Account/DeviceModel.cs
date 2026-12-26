using BiblePlanner.Client.App;

namespace BiblePlanner.Client.Account;

/// <summary>A device the account is signed in on.</summary>
public sealed class DeviceModel(string id) : Observable
{
    private string _name = "";
    private string _detail = "";
    private string _current = "";
    private string _moreName = "";
    private DeviceFormFactor _formFactor;
    private bool _isSigningOut;

    public string Id { get; } = id;
    public string Name { get => _name; private set => Set(ref _name, value); }

    /// <summary>Where it is, if known, and when it was last active.</summary>
    public string Detail { get => _detail; private set => Set(ref _detail, value); }

    /// <summary>Says it is this device, empty for another one.</summary>
    public string Current { get => _current; private set => Set(ref _current, value); }

    public string MoreName { get => _moreName; private set => Set(ref _moreName, value); }
    public DeviceFormFactor FormFactor { get => _formFactor; private set => Set(ref _formFactor, value); }
    public bool IsSigningOut { get => _isSigningOut; private set => Set(ref _isSigningOut, value); }

    internal void Update(DeviceState device, AppTexts texts)
    {
        Name = device.Name;
        var lastActive = RelativeTimeTexts.Of(device.LastActive, texts);
        Detail = device.Location is { } location ? $"{location} · {lastActive}" : lastActive;
        Current = device.IsCurrent ? texts.Strings.Get("account_details_this_device") : "";
        MoreName = $"{texts.Strings.Get("account_details_device_options")}, {Name}";
        FormFactor = device.FormFactor;
        IsSigningOut = device.IsSigningOut;
    }
}
