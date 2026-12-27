namespace BiblePlanner.Client.Episodes;

/// <summary>A line of the transcript, or a named part of the episode: where it starts, and whether it is being heard.</summary>
public sealed class PlayerLineModel(int number, string time, string heading, string text) : Observable
{
    private bool _isCurrent;

    /// <summary>The line's, which a click plays from.</summary>
    public int Number { get; } = number;

    public string Time { get; } = time;

    /// <summary>Who speaks; empty for a part.</summary>
    public string Heading { get; } = heading;

    public string Text { get; } = text;
    public string Name { get; } = heading == "" ? $"{text}, {time}" : $"{heading}: {text}";
    public bool IsCurrent { get => _isCurrent; internal set => Set(ref _isCurrent, value); }

    /// <summary>What a list says aloud for its row.</summary>
    public override string ToString() => Name;
}
