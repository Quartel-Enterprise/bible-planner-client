namespace BiblePlanner.Client.Reader;

public sealed class VerseModel(VerseState verse, ReaderStyle style) : Observable
{
    private bool _isFlashing;

    public int Number { get; } = verse.Number;
    public string Heading { get; } = verse.Heading ?? "";
    public string Text { get; } = verse.Text;
    public ReaderStyle Style { get; } = style;

    /// <summary>Whether a link just led here.</summary>
    public bool IsFlashing { get => _isFlashing; internal set => Set(ref _isFlashing, value); }
}
