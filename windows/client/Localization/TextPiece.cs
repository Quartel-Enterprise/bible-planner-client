namespace BiblePlanner.Client.Localization;

/// <param name="Argument">Which of the text's arguments it is, from 0, or null for the words around them.</param>
public sealed record TextPiece(string Text, int? Argument);
