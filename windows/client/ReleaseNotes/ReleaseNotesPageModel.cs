using BiblePlanner.Client.Account;
using BiblePlanner.Client.App;

namespace BiblePlanner.Client.ReleaseNotes;

/// <param name="Tag">What sets the version apart, empty for a past one.</param>
/// <param name="OpenName">What opens its page, with the version, to say aloud. Empty for one without a page.</param>
public sealed record ReleaseModel(string Version, string Date, string Tag, string OpenName, IReadOnlyList<string> Changes);

/// <summary>What changed in each version: draws nothing, only turns the shared state into what the page binds to.</summary>
public sealed class ReleaseNotesPageModel(Func<object, Task> send) : Observable
{
    private readonly LeaveOnce _leave = new(send, ReleaseNotesEvents.Back, TimeProvider.System);
    private ReleaseNotesState? _state;
    private AppTexts? _texts;
    private bool _isLoading = true;
    private string _notice = "";
    private IReadOnlyList<string> _tabs = [];
    private int _tabIndex = -1;
    // The one picked, until a state has it: one sent before would pick the previous tab again for a moment.
    private ReleaseNotesTab? _asked;
    private IReadOnlyList<ReleaseModel> _releases = [];

    public bool IsLoading { get => _isLoading; private set => Set(ref _isLoading, value); }

    /// <summary>Why there are none: they failed, this is the first version, or the later ones changed nothing here. Empty when there are some.</summary>
    public string Notice { get => _notice; private set => Set(ref _notice, value); }

    public IReadOnlyList<string> Tabs { get => _tabs; private set => Set(ref _tabs, value); }
    public int TabIndex { get => _tabIndex; private set => Set(ref _tabIndex, value); }
    public IReadOnlyList<ReleaseModel> Releases { get => _releases; private set => Set(ref _releases, value); }

    public void UpdateTexts(AppTexts texts)
    {
        _texts = texts;
        Draw();
    }

    public void Update(ReleaseNotesState state)
    {
        _state = state;
        Draw();
    }

    public Task SelectTabAsync(int index)
    {
        if (index < 0 || index == TabIndex || _state is not { } state) return Task.CompletedTask;
        _asked = state.Tabs[index];
        TabIndex = index;
        return send(ReleaseNotesEvents.SelectTab(state.Tabs[index]));
    }

    public Task OpenAsync(ReleaseModel release) => send(ReleaseNotesEvents.OpenRelease(release.Version));

    public Task OpenAllAsync() => send(ReleaseNotesEvents.OpenAll);

    public Task GoBackAsync() => _leave.LeaveAsync();

    private void Draw()
    {
        if (_state is not { } state || _texts is not { } texts) return;
        var strings = texts.Strings;
        IsLoading = state.Content == ReleaseNotesContent.Loading;
        Notice = state.Content switch
        {
            ReleaseNotesContent.Failed => strings.Get("release_notes_error_loading"),
            ReleaseNotesContent.FirstVersion => strings.Get("windows_release_notes_first_version"),
            ReleaseNotesContent.Empty => strings.Get("windows_release_notes_empty"),
            _ => "",
        };
        string[] tabs = [.. state.Tabs.Select(tab => strings.Get(tab switch
        {
            ReleaseNotesTab.PAST_VERSIONS => "release_notes_tab_past",
            ReleaseNotesTab.LATEST => "release_notes_tab_latest",
            _ => "release_notes_tab_upcoming",
        }))];
        if (!tabs.SequenceEqual(Tabs)) Tabs = tabs;
        // One no longer there is never going to be the selected one.
        if (_asked is { } asked && (asked == state.Tab || !state.Tabs.Contains(asked))) _asked = null;
        TabIndex = (_asked ?? state.Tab) is { } selected ? state.Tabs.ToList().IndexOf(selected) : -1;
        Releases = [.. state.Releases.Select(release => new ReleaseModel(
            release.Version,
            release.Date is { } date ? RelativeTimeTexts.Of(date, texts) : "",
            release.Type switch
            {
                ReleaseType.LATEST => strings.Get("release_notes_tag_latest"),
                ReleaseType.UPCOMING => strings.Get("release_notes_tag_upcoming"),
                _ => "",
            },
            release.HasPage ? $"{strings.Get("release_notes_view_all_github")}, {release.Version}" : "",
            release.Changes))];
    }
}
