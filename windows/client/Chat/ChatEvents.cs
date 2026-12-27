namespace BiblePlanner.Client.Chat;

/// <summary>What the chat sends the shared code, as the bridge reads it.</summary>
public static class ChatEvents
{
    public static readonly object Retry = new { type = "retry" };

    /// <summary>Opens the paywall, once the free questions run out.</summary>
    public static readonly object Subscribe = new { type = "subscribe" };

    /// <summary>Told only so the list is brought up to date: the app opens and closes it by itself.</summary>
    public static readonly object OpenHistory = new { type = "openHistory" };

    public static readonly object StartConversation = new { type = "startConversation" };
    public static readonly object Back = new { type = "back" };

    public static object ChangeInput(string text) => new { type = "changeInput", text };

    public static object Send(string text) => new { type = "send", text };

    public static object AskSuggestion(string text) => new { type = "askSuggestion", text };

    public static object Search(string query) => new { type = "search", query };

    public static object OpenConversation(string id) => new { type = "openConversation", id };

    public static object RenameConversation(string id, string title) => new { type = "renameConversation", id, title };

    public static object DeleteConversation(string id) => new { type = "deleteConversation", id };
}
