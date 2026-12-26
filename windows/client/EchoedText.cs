namespace BiblePlanner.Client;

/// <summary>
/// A text field's text over a state that answers each keystroke late: an answer to an older text never replaces what
/// was typed since, and any other text (the notes deleted from their dialog) does.
/// </summary>
public sealed class EchoedText
{
    private readonly List<string> _pendingEchoes = [];
    private string? _lastStateText;

    public string Text { get; private set; } = "";

    /// <summary>Whether the shared code has to be told.</summary>
    public bool Change(string text)
    {
        if (text == Text) return false;
        Text = text;
        _pendingEchoes.Add(text);
        return true;
    }

    public void Reset()
    {
        Text = "";
        _lastStateText = null;
        _pendingEchoes.Clear();
    }

    public void Sync(string stateText)
    {
        // A state that says what the last one did, sent before the keystrokes since were read, has no news of the text.
        var isRepeated = stateText == _lastStateText;
        _lastStateText = stateText;
        if (isRepeated && _pendingEchoes.Count > 0) return;
        var echo = _pendingEchoes.IndexOf(stateText);
        if (echo >= 0)
        {
            // The older ones too: a state may skip some.
            _pendingEchoes.RemoveRange(0, echo + 1);
            return;
        }
        if (stateText == Text) return;
        Text = stateText;
        _pendingEchoes.Clear();
    }
}
