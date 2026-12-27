namespace BiblePlanner.Client;

/// <summary>
/// What a field holds over a state that answers each change late: an answer to an older one never replaces what was done
/// since, and any other value (the notes deleted from their dialog) does.
/// </summary>
public class Echoed<T>(T initial)
{
    private readonly T _initial = initial;
    private readonly List<T> _pendingEchoes = [];
    private T? _lastState;
    private bool _hasState;

    public T Value { get; private set; } = initial;

    /// <summary>Whether the shared code has to be told.</summary>
    public bool Change(T value)
    {
        if (AreEqual(value, Value)) return false;
        Value = value;
        _pendingEchoes.Add(value);
        return true;
    }

    public void Reset()
    {
        Value = _initial;
        _lastState = default;
        _hasState = false;
        _pendingEchoes.Clear();
    }

    public void Sync(T state)
    {
        // A state that says what the last one did, sent before the changes since were read, has no news of the value.
        var isRepeated = _hasState && AreEqual(state, _lastState);
        (_lastState, _hasState) = (state, true);
        if (isRepeated && _pendingEchoes.Count > 0) return;
        var echo = _pendingEchoes.IndexOf(state);
        if (echo >= 0)
        {
            // The older ones too: a state may skip some.
            _pendingEchoes.RemoveRange(0, echo + 1);
            return;
        }
        if (AreEqual(state, Value)) return;
        Value = state;
        _pendingEchoes.Clear();
    }

    private static bool AreEqual(T? first, T? second) => EqualityComparer<T>.Default.Equals(first, second);
}
