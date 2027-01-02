using BiblePlanner.Client.Episodes;
using Microsoft.UI.Input;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Controls.Primitives;
using Microsoft.UI.Xaml.Input;
using Windows.System;
using Windows.UI.Core;

namespace BiblePlanner.App;

/// <summary>
/// The key pressed in a player, as the shared code names it, or null for one that isn't the player's: the control in
/// focus uses it, or it goes with Ctrl, Alt or the Windows key. A dialog's or a menu's never reach the page under it.
/// </summary>
internal static class PlayerKeys
{
    /// <summary>An arrow, Home or End, for PreviewKeyDown: before the control in focus, which may use it.</summary>
    public static string? FindNamed(XamlRoot root, KeyRoutedEventArgs e)
    {
        var key = e.Key switch
        {
            VirtualKey.Left => "left",
            VirtualKey.Right => "right",
            VirtualKey.Home => "home",
            VirtualKey.End => "end",
            _ => null,
        };
        // Alt and Left go back.
        if (key is null || e.KeyStatus.IsMenuKeyDown || IsHeld(VirtualKey.Control) || IsWindowsHeld()) return null;
        var isOwned = FocusManager.GetFocusedElement(root) switch
        {
            // A position bar's arrows skip, as a video site's do.
            Slider => key is "home" or "end",
            ListViewItem or SelectorBarItem => true,
            var focused => TakesText(focused),
        };
        return isOwned ? null : PlayerShortcuts.NameOf(key, IsHeld(VirtualKey.Shift));
    }

    /// <summary>What a key types, so that it is the same one on any keyboard.</summary>
    public static string? FindTyped(XamlRoot root, CharacterReceivedRoutedEventArgs e)
    {
        if (char.IsControl(e.Character) || IsWindowsHeld()) return null;
        // Alt opens menus, but with Control it is the AltGr some keyboards type a symbol like "?" with.
        if (e.KeyStatus.IsMenuKeyDown && (char.IsLetter(e.Character) || !IsHeld(VirtualKey.Control))) return null;
        var focused = FocusManager.GetFocusedElement(root);
        // The space bar presses the button in focus.
        if (e.Character == ' ' && focused is ButtonBase or ListViewItem or SelectorBarItem) return null;
        return TakesText(focused) ? null : PlayerShortcuts.NameOf(e.Character, IsHeld(VirtualKey.Shift));
    }

    // A selector goes to the choice that starts with what is typed.
    private static bool TakesText(object? focused) => focused is TextBox or PasswordBox or RichEditBox or ComboBox or ComboBoxItem;

    private static bool IsWindowsHeld() => IsHeld(VirtualKey.LeftWindows) || IsHeld(VirtualKey.RightWindows);

    private static bool IsHeld(VirtualKey key) =>
        InputKeyboardSource.GetKeyStateForCurrentThread(key).HasFlag(CoreVirtualKeyStates.Down);
}
