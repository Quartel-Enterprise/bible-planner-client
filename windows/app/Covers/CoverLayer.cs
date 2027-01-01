using System.Text;
using BiblePlanner.Client.Covers;
using CommunityToolkit.WinUI.Lottie;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Automation.Peers;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Media;

namespace BiblePlanner.App.Covers;

/// <summary>One of the two copies of a cover, the grey one or the colored one.</summary>
internal sealed class CoverLayer
{
    // Each takes a processor for a moment, and a fast scroll asks for many.
    private static readonly SemaphoreSlim Loads = new(2);

    private Task<bool>? _load;
    private int _version;

    public CoverLayer() => AutomationProperties.SetAccessibilityView(Player, AccessibilityView.Raw);

    public AnimatedVisualPlayer Player { get; } = new() { AutoPlay = false, Stretch = Stretch.Fill };

    public bool IsLoaded => Player.IsAnimatedVisualLoaded;

    /// <summary>False when the file can't be drawn, or was let go meanwhile.</summary>
    public Task<bool> LoadAsync(string json) => _load ??= ReadAsync(json);

    public void Unload()
    {
        _version++;
        _load = null;
        Player.Source = null;
    }

    public void Repeat(CoverSegment segment)
    {
        Player.PlaybackRate = 1;
        _ = Player.PlayAsync(segment.From, segment.To, looped: true);
    }

    public async Task PlayOnceAsync(double from, double to, double rate)
    {
        Player.PlaybackRate = rate;
        await Player.PlayAsync(from, to, looped: false);
    }

    private async Task<bool> ReadAsync(string json)
    {
        var version = _version;
        await Loads.WaitAsync();
        try
        {
            if (version != _version) return false;
            // Hundreds of kilobytes, read and written again.
            var ordered = await Task.Run(() => Encoding.UTF8.GetBytes(CoverLayerOrder.Fix(json)));
            if (version != _version) return false;
            using var stream = new MemoryStream(ordered);
            var source = new LottieVisualSource();
            await source.SetSourceAsync(stream.AsInputStream());
            if (version != _version) return false;
            Player.Source = source;
            return IsLoaded;
        }
        catch (Exception exception)
        {
            AppLog.Write($"A cover can't be drawn: {exception.Message}");
            return false;
        }
        finally
        {
            Loads.Release();
        }
    }
}
