namespace BiblePlanner.Client.Chat;

public sealed record ConversationModel(string Id, string Title, string Preview, string Time, bool IsActive, string MoreName)
{
    /// <summary>What a screen reader says for it.</summary>
    public string Name => Preview == "" ? $"{Title}, {Time}" : $"{Title}, {Preview}, {Time}";
}

public sealed record ConversationGroupModel(string Title, IReadOnlyList<ConversationModel> Conversations);
