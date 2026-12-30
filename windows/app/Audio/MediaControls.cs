using BiblePlanner.Client.Audio;
using Windows.Media;
using Windows.Media.Playback;
using Windows.Storage.Streams;

namespace BiblePlanner.App.Audio;

/// <summary>What plays in Windows' media controls, with the keyboard's media keys.</summary>
internal sealed class MediaControls(Action<MediaButton> onPress)
{
    private SystemMediaTransportControls? _controls;
    // It is told again every second, and a new cover would be downloaded each time.
    private (string Title, string Subtitle, string? Artwork)? _shown;

    public void Show(MediaPlayer player, AudioCommand playing)
    {
        var controls = _controls ??= Create(player);
        controls.IsEnabled = true;
        (controls.IsPlayEnabled, controls.IsPauseEnabled, controls.IsStopEnabled) = (true, true, true);
        (controls.IsNextEnabled, controls.IsPreviousEnabled) = (true, true);
        (controls.IsFastForwardEnabled, controls.IsRewindEnabled) = (playing.CanSkip, playing.CanSkip);
        controls.PlaybackStatus = playing.IsPlaying ? MediaPlaybackStatus.Playing : MediaPlaybackStatus.Paused;
        ShowTexts(controls.DisplayUpdater, playing);
        // One still loading has no time to show, nor the time of the one before.
        var total = playing.IsLoaded ? TimeSpan.FromMilliseconds(playing.Total) : TimeSpan.Zero;
        var elapsed = TimeSpan.FromMilliseconds(playing.Elapsed);
        // The time counts at the chosen speed, not the file's, and no seek is taken: the bar only shows it.
        controls.UpdateTimelineProperties(new SystemMediaTransportControlsTimelineProperties
        {
            EndTime = total,
            MaxSeekTime = TimeSpan.Zero,
            Position = elapsed < total ? elapsed : total,
        });
    }

    public void Hide()
    {
        if (_controls is not { } controls) return;
        _shown = null;
        controls.DisplayUpdater.ClearAll();
        controls.DisplayUpdater.Update();
        controls.PlaybackStatus = MediaPlaybackStatus.Closed;
        controls.IsEnabled = false;
    }

    private void ShowTexts(SystemMediaTransportControlsDisplayUpdater display, AudioCommand playing)
    {
        // By the picture's key, since its address changes with each renewed permission.
        var texts = (playing.Title, playing.Subtitle, playing.ArtworkKey);
        if (texts == _shown) return;
        _shown = texts;
        display.Type = MediaPlaybackType.Music;
        display.MusicProperties.Title = playing.Title;
        display.MusicProperties.Artist = playing.Subtitle;
        // A downloaded episode's picture is a file, which CreateFromUri refuses: its titles still show, with no picture.
        display.Thumbnail = Uri.TryCreate(playing.ArtworkUrl, UriKind.Absolute, out var artwork) && !artwork.IsFile
            ? RandomAccessStreamReference.CreateFromUri(artwork)
            : null;
        display.Update();
    }

    private SystemMediaTransportControls Create(MediaPlayer player)
    {
        var controls = player.SystemMediaTransportControls;
        controls.ButtonPressed += (_, args) =>
        {
            MediaButton? button = args.Button switch
            {
                SystemMediaTransportControlsButton.Play => MediaButton.Play,
                SystemMediaTransportControlsButton.Pause => MediaButton.Pause,
                SystemMediaTransportControlsButton.Stop => MediaButton.Stop,
                SystemMediaTransportControlsButton.Next => MediaButton.Next,
                SystemMediaTransportControlsButton.Previous => MediaButton.Previous,
                SystemMediaTransportControlsButton.FastForward => MediaButton.FastForward,
                SystemMediaTransportControlsButton.Rewind => MediaButton.Rewind,
                _ => null,
            };
            if (button is { } pressed) onPress(pressed);
        };
        return controls;
    }
}
