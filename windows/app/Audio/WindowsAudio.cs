using BiblePlanner.Client.Audio;
using Microsoft.UI.Dispatching;
using Windows.Media.Core;
using Windows.Media.Playback;

namespace BiblePlanner.App.Audio;

/// <summary>Plays what the shared code asks for with Windows' own player, and tells it where the voice is.</summary>
internal sealed class WindowsAudio
{
    // How often it says where it is, which the shared code fills in between.
    private static readonly TimeSpan ReportInterval = TimeSpan.FromMilliseconds(200);
    // Closer than this it is already there, and a seek to the same place may never complete.
    private static readonly TimeSpan SamePlace = TimeSpan.FromMilliseconds(20);

    // A seek that ended leaves the voice this close to where it was asked to go.
    private static readonly TimeSpan NearPlace = TimeSpan.FromMilliseconds(500);
    // In milliseconds. One that never says it ended must not hold the position for good.
    private const long LongestSeek = 3000;
    private const long NextSeekWait = 300;

    private readonly Func<object, Task> _send;
    private readonly DispatcherQueue _queue;
    private readonly bool _isSilent;
    private readonly DispatcherQueueTimer _reports;
    private readonly MediaControls _controls;
    // Made on the first sound, so opening the app never waits for it.
    private MediaPlayer? _player;
    private string? _source;
    private bool _isFile;
    private bool _isOpened;
    private bool _isWanted;
    private int _playbackId;
    private int _take;
    private double _speed = 1;
    // Where a source still opening starts, and where a seek still on its way goes.
    private TimeSpan? _target;
    private long _soughtAt;

    /// <param name="isSilent">For an automated run, whose sound and media controls would come up on the person's PC.</param>
    public WindowsAudio(Func<object, Task> send, DispatcherQueue queue, bool isSilent)
    {
        (_send, _queue, _isSilent) = (send, queue, isSilent);
        _controls = new MediaControls(button => _queue.TryEnqueue(() => _ = _send(AudioEvents.Press(button))));
        _reports = queue.CreateTimer();
        _reports.Interval = ReportInterval;
        _reports.Tick += (_, _) => Report();
    }

    /// <summary>Whether a voice is meant to be heard now, also while it loads.</summary>
    public bool IsPlaying => _isWanted;

    public void Handle(AudioCommand command)
    {
        try
        {
            Run(command);
        }
        catch (Exception exception)
        {
            // One sound that doesn't play is told as such, and never stops the app.
            AppLog.Write($"The audio didn't {command.Type}: {exception}");
            if (command.Type is not (AudioCommand.Show or AudioCommand.Hide) && _source is not null) Fail(isFileUnreadable: false);
        }
    }

    private void Run(AudioCommand command)
    {
        switch (command.Type)
        {
            case AudioCommand.Play:
                Play(command);
                break;
            case AudioCommand.Seek:
                _take = command.Take;
                if (_source is null) break;
                SeekTo(TimeSpan.FromMilliseconds(command.Position));
                Report();
                break;
            case AudioCommand.SetSpeed:
                (_take, _speed) = (command.Take, command.Speed);
                if (_isOpened && _player is { } player) player.PlaybackSession.PlaybackRate = _speed;
                Report();
                break;
            case AudioCommand.Pause:
                _take = command.Take;
                _isWanted = false;
                _player?.Pause();
                _reports.Stop();
                // Where it really stopped, which is where it goes on from.
                Report();
                break;
            case AudioCommand.Release:
                Release();
                break;
            case AudioCommand.Show when !_isSilent:
                _controls.Show(GetPlayer(), command);
                break;
            case AudioCommand.Hide:
                _controls.Hide();
                break;
        }
    }

    /// <summary>Silence, once there is no process to say what comes next.</summary>
    public void Stop()
    {
        Release();
        _controls.Hide();
    }

    private void Play(AudioCommand command)
    {
        (_playbackId, _take, _speed, _isWanted) = (command.PlaybackId, command.Take, command.Speed, true);
        var position = TimeSpan.FromMilliseconds(command.Position);
        var source = command.File ?? command.Url;
        if (source == _source && _isOpened)
        {
            Start(position);
            return;
        }
        // A file that went away is downloaded again, as a broken one is.
        if (command.File is { } file && !File.Exists(file))
        {
            Fail(isFileUnreadable: true);
            return;
        }
        Uri? address = null;
        if (command.File is null && !Uri.TryCreate(source, UriKind.Absolute, out address))
        {
            Fail(isFileUnreadable: false);
            return;
        }
        _target = position;
        if (source == _source) return;
        (_source, _isFile, _isOpened) = (source, command.File is not null, false);
        Load(address is null ? OpenFile(source!) : MediaSource.CreateFromUri(address));
    }

    // Opened here, since a path read as an address breaks on a percent sign. Whoever drops the file from the cache still can.
    private static MediaSource OpenFile(string path) => MediaSource.CreateFromStream(
        new FileStream(path, FileMode.Open, FileAccess.Read, FileShare.ReadWrite | FileShare.Delete).AsRandomAccessStream(),
        Path.GetExtension(path).Equals(".mp3", StringComparison.OrdinalIgnoreCase) ? "audio/mpeg" : "audio/mp4");

    // Without the one before, or its file stays in use and the cache couldn't drop it.
    private void Load(MediaSource? source)
    {
        var player = GetPlayer();
        var previous = player.Source as MediaSource;
        player.Source = source;
        previous?.Dispose();
    }

    private void Start(TimeSpan position)
    {
        var player = GetPlayer();
        var end = player.PlaybackSession.NaturalDuration;
        // The player would start over from there.
        if (_isWanted && end > TimeSpan.Zero && position >= end)
        {
            Finish();
            return;
        }
        SeekTo(position);
        player.PlaybackSession.PlaybackRate = _speed;
        if (!_isWanted) return;
        player.Play();
        _reports.Start();
    }

    private void Finish()
    {
        _isWanted = false;
        _reports.Stop();
        _ = _send(AudioEvents.Ended(_playbackId));
    }

    private void SeekTo(TimeSpan position)
    {
        if (!_isOpened || _player is not { } player)
        {
            _target = position;
            return;
        }
        // Past the end there is nothing to go to, and the player stops at its last moment.
        var end = player.PlaybackSession.NaturalDuration;
        if (end > TimeSpan.Zero && position > end) position = end;
        var isThere = _target is null && (player.PlaybackSession.Position - position).Duration() < SamePlace;
        if (isThere) return;
        (_target, _soughtAt) = (position, Environment.TickCount64);
        player.PlaybackSession.Position = position;
    }

    // The end of a seek may be of the one before, with the last one still on its way.
    private void EndSeek()
    {
        if (_target is not { } target || _player is not { } player) return;
        var isThere = (player.PlaybackSession.Position - target).Duration() < NearPlace;
        if (isThere || Environment.TickCount64 - _soughtAt > LongestSeek) _target = null;
        // Of the one before, or of this one and not where it was asked to go: the next one, if any, comes shortly.
        else _soughtAt = Math.Min(_soughtAt, Environment.TickCount64 - LongestSeek + NextSeekWait);
    }

    // While a seek is on its way the player still says where it was.
    private void Report()
    {
        if (_player is not { } player || _source is null) return;
        if (_isOpened && Environment.TickCount64 - _soughtAt > LongestSeek) EndSeek();
        var isAdvancing = _target is null && _isWanted && player.PlaybackSession.PlaybackState == MediaPlaybackState.Playing;
        _ = _send(AudioEvents.Position(_take, _target ?? player.PlaybackSession.Position, isAdvancing));
    }

    private void Release()
    {
        _isWanted = false;
        _reports.Stop();
        (_source, _isOpened, _target) = (null, false, null);
        if (_player is not null) Load(null);
    }

    private void Fail(bool isFileUnreadable)
    {
        var playbackId = _playbackId;
        Release();
        _ = _send(AudioEvents.Failed(playbackId, isFileUnreadable));
    }

    private MediaPlayer GetPlayer()
    {
        if (_player is not null) return _player;
        // Its own link to the media controls would answer the buttons before the shared code.
        var player = new MediaPlayer { AudioCategory = MediaPlayerAudioCategory.Speech, IsMuted = _isSilent };
        player.CommandManager.IsEnabled = false;
        // They come on threads of the player, and may be of a source already left.
        void On(IMediaPlaybackSource source, Action action) => _queue.TryEnqueue(() =>
        {
            if (_source is not null && ReferenceEquals(source, player.Source)) action();
        });
        player.MediaOpened += (sender, _) => On(sender.Source, () =>
        {
            _isOpened = true;
            var start = _target ?? TimeSpan.Zero;
            _target = null;
            Start(start);
        });
        player.MediaEnded += (sender, _) => On(sender.Source, () =>
        {
            // One of before a new start of the same source, whose seek is on its way.
            EndSeek();
            if (_target is null && _isWanted) Finish();
        });
        player.MediaFailed += (sender, args) => On(sender.Source, () =>
        {
            AppLog.Write($"The audio didn't play: {args.Error} {args.ExtendedErrorCode?.HResult:X8}");
            // A cut file fails in more than one way, and downloading it again is what may solve any of them.
            var isBroken = args.Error is not (MediaPlayerError.NetworkError or MediaPlayerError.Aborted);
            Fail(isBroken && _isFile);
        });
        player.PlaybackSession.SeekCompleted += (_, _) => On(player.Source, () =>
        {
            EndSeek();
            Report();
        });
        player.PlaybackSession.PlaybackStateChanged += (_, _) => On(player.Source, () =>
        {
            if (_isWanted) Report();
        });
        return _player = player;
    }
}
