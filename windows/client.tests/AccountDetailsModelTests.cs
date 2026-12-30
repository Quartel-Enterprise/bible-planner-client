using BiblePlanner.Client.App;
using BiblePlanner.Client.Account;
using BiblePlanner.Client.EditProfile;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class AccountDetailsModelTests
{
    private static readonly RelativeTimeState Now = new(RelativeTimeKind.Now, null, null);
    private static readonly DeviceState Phone = new("2", "Phone", DeviceFormFactor.PHONE, false, "Recife, Brazil", Now, false);

    private static readonly AccountDetailsState Loaded = new(
        IsLoading: false,
        "Ana",
        "ana@example.com",
        PhotoUrl: null,
        new AccountInfoState(LoginMethod.OTHER, new(RelativeTimeKind.Yesterday, null, null), new TimeOnly(9, 5), new DateOnly(2026, 1, 5)),
        [Phone with { Id = "1", Name = "PC", IsCurrent = true, Location = null }, Phone],
        IsDevicesExpanded: false);

    private readonly Recorder _shared = new();
    private readonly AccountDetailsModel _model;

    public AccountDetailsModelTests()
    {
        _model = new AccountDetailsModel(_shared.SendAsync);
        _model.UpdateTexts(Recorder.Texts());
    }

    [Fact]
    public void Shows_who_the_account_is_and_how_it_signs_in()
    {
        _model.Update(Loaded);

        Assert.Equal(("Ana", "ana@example.com", false), (_model.Title, _model.Email, _model.IsLoading));
        Assert.Equal(("Email", "Jan 5, 2026"), (_model.LoginMethod, _model.CreatedOn));
        // The space before AM is a narrow one on some systems.
        Assert.Matches(@"^Yesterday, 9:05[ \u202F]AM$", _model.LastLogin);
    }

    [Fact]
    public void Goes_by_the_email_without_a_name()
    {
        _model.Update(Loaded with { Name = null });

        Assert.Equal(("ana@example.com", "", ""), (_model.Title, _model.Email, _model.Name));
    }

    [Fact]
    public void Says_what_is_not_known()
    {
        _model.Update(Loaded with { Info = new AccountInfoState(LoginMethod.APPLE, null, null, null) });

        Assert.Equal(("Apple", "—", "—"), (_model.LoginMethod, _model.LastLogin, _model.CreatedOn));
    }

    [Fact]
    public void Waits_for_the_account_and_its_devices()
    {
        _model.Update(new AccountDetailsState(true, null, null, null, null, null, false));

        Assert.Equal((true, false, ""), (_model.IsLoading, _model.HasInfo, _model.DeviceCount));
        Assert.Empty(_model.Devices);
    }

    [Fact]
    public void Lists_the_devices_and_tells_this_one()
    {
        _model.Update(Loaded);

        Assert.Equal("2 active", _model.DeviceCount);
        Assert.Equal(["PC", "Phone"], _model.Devices.Select(device => device.Name));
        Assert.Equal(["THIS DEVICE", ""], _model.Devices.Select(device => device.Current));
        Assert.Equal(["Active now", "Recife, Brazil · Active now"], _model.Devices.Select(device => device.Detail));
        Assert.Equal("Device options, Phone", _model.Devices[1].MoreName);
    }

    [Theory]
    [InlineData(RelativeTimeKind.MinutesAgo, 3, "3 min ago")]
    [InlineData(RelativeTimeKind.LastWeek, null, "Last week")]
    [InlineData(RelativeTimeKind.LastMonth, null, "Last month")]
    [InlineData(RelativeTimeKind.Tomorrow, null, "Tomorrow")]
    public void Says_when_a_device_was_last_active(RelativeTimeKind kind, int? count, string text)
    {
        _model.Update(Loaded with { Devices = [Phone with { Location = null, LastActive = new(kind, count, null) }] });

        Assert.Equal(text, _model.Devices[0].Detail);
    }

    [Fact]
    public async Task Tells_only_what_changes_of_the_devices_being_open()
    {
        _model.Update(Loaded with { IsDevicesExpanded = true });

        await _model.SetDevicesExpandedAsync(true);
        await _model.SetDevicesExpandedAsync(false);

        Assert.Equal(["""{"type":"toggleDevices"}"""], _shared.Sent);
    }

    [Fact]
    public async Task Closes_the_devices_again_before_the_first_answer()
    {
        _model.Update(Loaded);

        await _model.SetDevicesExpandedAsync(true);
        await _model.SetDevicesExpandedAsync(false);
        _model.Update(Loaded with { IsDevicesExpanded = true });
        Assert.False(_model.IsDevicesExpanded);
        _model.Update(Loaded);

        Assert.False(_model.IsDevicesExpanded);
        Assert.Equal(2, _shared.Sent.Count);
    }

    [Fact]
    public void Stops_waiting_for_an_account_that_is_gone()
    {
        _model.Update(new AccountDetailsState(false, null, null, null, null, null, false));

        Assert.Equal((false, false), (_model.IsLoading, _model.HasInfo));
    }

    [Theory]
    [InlineData(800, 600, 400, 300)]
    [InlineData(600, 1200, 300, 600)]
    public void Fills_the_circle_with_the_shorter_side_of_a_photo(int width, int height, double shownWidth, double shownHeight)
    {
        var state = new CropPhotoState("photo.jpg", width, height, 1, 1, 3, 0, 0, 0, 1, 1);

        Assert.Equal((shownWidth, shownHeight), state.SizeIn(300));
    }

    [Theory]
    [InlineData(EditProfileMessage.PHOTO_SYNCED, NoticeKind.Success)]
    [InlineData(EditProfileMessage.PHOTO_REMOVED, NoticeKind.Success)]
    [InlineData(EditProfileMessage.PHOTO_UPDATED, NoticeKind.Success)]
    [InlineData(EditProfileMessage.PHOTO_UNREADABLE, NoticeKind.Error)]
    [InlineData(EditProfileMessage.PHOTO_TOO_LARGE, NoticeKind.Error)]
    public void Says_what_became_of_the_photo(EditProfileMessage message, NoticeKind kind)
    {
        var notice = new PhotoAction("notify", message).ToNotice(Recorder.Texts().Strings);

        Assert.Equal(kind, notice.Kind);
        Assert.NotEmpty(notice.Text);
    }

    [Theory]
    [InlineData(AccountDetailsMessage.DEVICE_SIGNED_OUT, NoticeKind.Success)]
    [InlineData(AccountDetailsMessage.ACTION_ERROR, NoticeKind.Error)]
    public void Says_whether_the_device_was_signed_out(AccountDetailsMessage message, NoticeKind kind) =>
        Assert.Equal(kind, AccountDetailsModel.NoticeOf(message, Recorder.Texts().Strings).Kind);
}
