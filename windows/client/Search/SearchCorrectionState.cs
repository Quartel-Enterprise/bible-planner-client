namespace BiblePlanner.Client.Search;

/// <summary>Nothing matched what was typed, so what is shown is the closest name's.</summary>
public sealed record SearchCorrectionState(
    string ShownName,
    string TypedQuery,
    IReadOnlyList<SearchSuggestionState> Suggestions);

public sealed record SearchSuggestionState(string Id, string Name);
