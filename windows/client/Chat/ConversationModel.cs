namespace BiblePlanner.Client.Chat;

public sealed record ConversationModel(string Id, string Title, string Preview, string Time, bool IsActive, string MoreName)
{
    /// <summary>The title on the one line it has. Renaming starts from <see cref="Title"/>, as it is.</summary>
    public string TitleLine => LineBreaks.Join(Title);

    /// <summary>What a screen reader says for it.</summary>
    public string Name => Preview == "" ? $"{TitleLine}, {Time}" : $"{TitleLine}, {Preview}, {Time}";
}

public sealed record ConversationGroupModel(string Title, IReadOnlyList<ConversationModel> Conversations);
