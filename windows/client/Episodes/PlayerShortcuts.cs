using BiblePlanner.Client.Localization;

namespace BiblePlanner.Client.Episodes;

/// <summary>A line of the list of shortcuts.</summary>
public sealed record ShortcutRow(string Name, string Keys);

/// <summary>What the keys do in the player, and how the list says it.</summary>
public static class PlayerShortcuts
{
    private const string Shift = "shift+";

    /// <summary>The one of a key, or null for a key that does nothing here.</summary>
    public static PlayerShortcut? Find(IReadOnlyList<PlayerShortcutState> shortcuts, string key) => shortcuts
        .Where(shortcut => IsOffered(shortcut.Shortcut) && shortcut.Keys.Contains(key))
        .Select(shortcut => (PlayerShortcut?)shortcut.Shortcut)
        .FirstOrDefault();

    /// <summary>
    /// How the shared code names the key that types a character. A letter goes by whether Shift is held, since Caps Lock
    /// types a capital one too.
    /// </summary>
    public static string NameOf(char character, bool isShiftHeld) => character switch
    {
        ' ' => "space",
        _ when char.IsLetter(character) => NameOf(char.ToLowerInvariant(character).ToString(), isShiftHeld),
        _ => character.ToString(),
    };

    /// <summary>The same for a key that types nothing.</summary>
    public static string NameOf(string key, bool isShiftHeld) => (isShiftHeld ? Shift : "") + key;

    public static IReadOnlyList<ShortcutRow> RowsOf(IReadOnlyList<PlayerShortcutState> shortcuts, AppStrings strings) =>
    [
        .. shortcuts
            .Where(shortcut => IsOffered(shortcut.Shortcut) && shortcut.Keys.Count > 0)
            .Select(shortcut => new ShortcutRow(strings.Get(TextNameOf(shortcut.Shortcut)), KeysOf(shortcut, strings))),
    ];

    // The app's volume is Windows'.
    private static bool IsOffered(PlayerShortcut shortcut) => shortcut is not (
        PlayerShortcut.MUTE or PlayerShortcut.VOLUME_UP or PlayerShortcut.VOLUME_DOWN);

    private static string KeysOf(PlayerShortcutState shortcut, AppStrings strings) =>
        shortcut.Shortcut == PlayerShortcut.SEEK_TO_PERCENT
            ? strings.Get("episode_player_key_digits")
            : string.Join($" {strings.Get("episode_player_key_or")} ", shortcut.Keys.Select(key => KeyOf(key, strings)));

    private static string KeyOf(string key, AppStrings strings) => key switch
    {
        "space" or "left" or "right" or "up" or "down" => strings.Get($"episode_player_key_{key}"),
        "home" => "Home",
        "end" => "End",
        _ when key.StartsWith(Shift, StringComparison.Ordinal) => $"Shift + {key[Shift.Length..].ToUpperInvariant()}",
        _ => key.ToUpperInvariant(),
    };

    private static string TextNameOf(PlayerShortcut shortcut) => shortcut switch
    {
        PlayerShortcut.SLOWER => "episode_player_speed_slower",
        PlayerShortcut.FASTER => "episode_player_speed_faster",
        PlayerShortcut.PREVIOUS_EPISODE => "episode_player_previous_episode",
        PlayerShortcut.NEXT_EPISODE => "episode_player_next_episode",
        PlayerShortcut.FULL_SCREEN => "episode_player_full_screen",
        PlayerShortcut.THEATER_MODE => "episode_player_theater_mode",
        PlayerShortcut.MINIMIZE => "episode_player_minimize",
        PlayerShortcut.TRANSCRIPT => "episode_player_transcript",
        PlayerShortcut.SHORTCUTS_LIST => "episode_player_shortcuts",
        _ => $"episode_player_shortcut_{shortcut.ToString().ToLowerInvariant()}",
    };
}
