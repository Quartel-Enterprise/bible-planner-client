using System.Text;
using System.Text.Json;
using BiblePlanner.App.Covers;
using CommunityToolkit.WinUI.Lottie;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Automation.Peers;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Media;

namespace BiblePlanner.App.Connection;

/// <summary>
/// The book and the cloud that tell what happened, in the theme's colors. With Windows' animations off it stands on one
/// frame. The title under it says the same, so a screen reader skips it.
/// </summary>
internal sealed partial class ConnectionAnimation : Grid
{
    // As ConnectionAnimations.STILL_FRAME: every part of the drawing is in place.
    private const double StillFrame = 140;
    private const double Ratio = 320.0 / 220.0;

    private readonly AnimatedVisualPlayer _player = new() { AutoPlay = false, Stretch = Stretch.Uniform };
    // Only where something is drawn: it hears every message of the window.
    private WindowsAnimations? _animations;
    private string _drawing = "";
    private (string, bool) _shown;
    private double _firstFrame;
    private double _frames = 1;
    private int _version;

    public ConnectionAnimation(double width = 240)
    {
        Width = width;
        Height = width / Ratio;
        Children.Add(_player);
        AutomationProperties.SetAccessibilityView(_player, AccessibilityView.Raw);
        ActualThemeChanged += (_, _) => _ = ShowAsync();
        Loaded += (_, _) => _ = ShowAsync();
    }

    /// <summary>The name of the drawing's file; empty for none.</summary>
    public string Drawing
    {
        get => _drawing;
        set
        {
            _drawing = value;
            _ = ShowAsync();
        }
    }

    private async Task ShowAsync()
    {
        if (!IsLoaded) return;
        // None left to show: a loop nobody sees would go on drawing.
        if (_drawing == "")
        {
            _player.Stop();
            return;
        }
        _animations ??= new WindowsAnimations(this, Play);
        var wanted = (_drawing, ActualTheme == ElementTheme.Dark);
        if (wanted == _shown && _player.Source is not null)
        {
            Play();
            return;
        }
        _shown = wanted;
        var version = ++_version;
        try
        {
            var file = Path.Combine(
                AppContext.BaseDirectory,
                "Assets",
                "Connection",
                $"connection_{wanted._drawing}_{(wanted.Item2 ? "dark" : "light")}.json");
            var json = await File.ReadAllBytesAsync(file);
            using var document = JsonDocument.Parse(json);
            var firstFrame = document.RootElement.GetProperty("ip").GetDouble();
            var frames = document.RootElement.GetProperty("op").GetDouble() - firstFrame;
            using var stream = new MemoryStream(json);
            var source = new LottieVisualSource();
            await source.SetSourceAsync(stream.AsInputStream());
            if (version != _version) return;
            (_firstFrame, _frames) = (firstFrame, frames);
            _player.Source = source;
            Play();
        }
        catch (Exception exception)
        {
            // The text says everything the drawing does.
            AppLog.Write($"A drawing of the connection can't be shown: {exception.Message}");
        }
    }

    private void Play()
    {
        if (!_player.IsAnimatedVisualLoaded || _drawing == "") return;
        if (_animations?.IsOn == true)
        {
            _ = _player.PlayAsync(0, 1, looped: true);
            return;
        }
        _player.Stop();
        _player.SetProgress(Math.Clamp((StillFrame - _firstFrame) / _frames, 0, 1));
    }
}
