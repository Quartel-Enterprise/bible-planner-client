using BiblePlanner.Client.App;

namespace BiblePlanner.Client.Legal;

/// <summary>The privacy policy or the terms: draws nothing, only turns the shared state into what the page binds to.</summary>
public sealed class LegalPageModel(Func<object, Task> send) : Observable
{
    private readonly LeaveOnce _leave = new(send, LegalEvents.Back, TimeProvider.System);
    private LegalState? _state;
    private AppTexts? _texts;
    private bool _isLoading = true;
    private bool _hasFailed;
    private string _title = "";
    private string _updated = "";
    private IReadOnlyList<LegalBlockState> _blocks = [];

    public bool IsLoading { get => _isLoading; private set => Set(ref _isLoading, value); }

    /// <summary>Whether there is no text at all, saved or downloaded.</summary>
    public bool HasFailed { get => _hasFailed; private set => Set(ref _hasFailed, value); }

    public string Title { get => _title; private set => Set(ref _title, value); }
    public string Updated { get => _updated; private set => Set(ref _updated, value); }
    public IReadOnlyList<LegalBlockState> Blocks { get => _blocks; private set => Set(ref _blocks, value); }

    /// <summary>The block to open at, null for the top.</summary>
    public int? Focus => _state?.Focus;

    public void UpdateTexts(AppTexts texts)
    {
        _texts = texts;
        Draw();
    }

    public void Update(LegalState state)
    {
        _state = state;
        Draw();
    }

    public Task OpenLinkAsync(LegalLinkState link) => send(LegalEvents.OpenLink(link));

    public Task RetryAsync() => send(LegalEvents.Retry);

    public Task GoBackAsync() => _leave.LeaveAsync();

    private void Draw()
    {
        if (_state is not { } state || _texts is not { } texts) return;
        var strings = texts.Strings;
        Title = state.Title ?? strings.Get(
            state.Page == LegalPageKind.PRIVACY_POLICY ? "legal_privacy_policy" : "legal_terms_of_service");
        Updated = state.Updated is { } date ? strings.Get("legal_last_updated", texts.DateWithYear(date)) : "";
        HasFailed = state.HasFailed;
        IsLoading = state.Title is null && !state.HasFailed;
        // Every state brings its blocks anew, the same text too (a download that failed under the saved one): drawing
        // them again would take the reader's selection and focus.
        if (!AreSame(Blocks, state.Blocks, IsSame)) Blocks = state.Blocks;
    }

    private static bool IsSame(LegalBlockState block, LegalBlockState other) =>
        block.Kind == other.Kind
        && block.Text.SequenceEqual(other.Text)
        && AreSame(block.Lines, other.Lines, (line, otherLine) => line.SequenceEqual(otherLine))
        && AreSame(block.Blocks, other.Blocks, IsSame)
        && AreSame(block.Rows, other.Rows, (row, otherRow) => AreSame(row, otherRow, (cell, otherCell) => cell.SequenceEqual(otherCell)));

    private static bool AreSame<T>(IReadOnlyList<T> items, IReadOnlyList<T> others, Func<T, T, bool> isSame) =>
        items.Count == others.Count && items.Zip(others).All(pair => isSame(pair.First, pair.Second));
}
