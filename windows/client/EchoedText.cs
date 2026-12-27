namespace BiblePlanner.Client;

/// <summary>A text field's text.</summary>
public sealed class EchoedText() : Echoed<string>("")
{
    public string Text => Value;
}
