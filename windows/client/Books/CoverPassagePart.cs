namespace BiblePlanner.Client.Books;

/// <summary>A piece of the line that says which passages inspired the cover: words, or a passage to open.</summary>
/// <param name="Reference">The passage as the shared code takes it back, null for words.</param>
/// <param name="Name">What a screen reader says for the passage, with its book.</param>
public sealed record CoverPassagePart(string Text, string? Reference = null, string Name = "");
