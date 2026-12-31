using System.Diagnostics;
using System.Numerics;
using BiblePlanner.Client.Covers;
using Microsoft.UI.Composition;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Hosting;
using Microsoft.UI.Xaml.Media;
using Windows.Foundation;

namespace BiblePlanner.App.Covers;

/// <summary>
/// The animated cover of a book, grey with its own colors rising from the bottom as the book is read. It is as wide as it
/// is told and as tall as its drawing; a lower one is cut at the top.
/// </summary>
/// <remarks>
/// Only near the screen it has its files, and only on it it moves. It is decoration: what is beside it says the book's name.
/// The page it is in has to be an <see cref="ICoverHost"/>.
/// </remarks>
public sealed partial class CoverView : Panel
{
    public static readonly DependencyProperty BookProperty = DependencyProperty.Register(
        nameof(Book),
        typeof(string),
        typeof(CoverView),
        new PropertyMetadata("", (sender, _) => ((CoverView)sender).ShowOther()));

    public static readonly DependencyProperty KindProperty = DependencyProperty.Register(
        nameof(Kind),
        typeof(CoverKind),
        typeof(CoverView),
        new PropertyMetadata(CoverKind.BOOK, (sender, _) => ((CoverView)sender).ShowOther()));

    public static readonly DependencyProperty ReadShareProperty = DependencyProperty.Register(
        nameof(ReadShare),
        typeof(double),
        typeof(CoverView),
        new PropertyMetadata(0.0, (sender, _) => ((CoverView)sender).TakeShare()));

    public static readonly DependencyProperty IsFinaleVisibleProperty = DependencyProperty.Register(
        nameof(IsFinaleVisible),
        typeof(bool),
        typeof(CoverView),
        new PropertyMetadata(false, (sender, _) => ((CoverView)sender).Update()));

    public static readonly DependencyProperty IsFinalePlayingProperty = DependencyProperty.Register(
        nameof(IsFinalePlaying),
        typeof(bool),
        typeof(CoverView),
        new PropertyMetadata(false, (sender, _) => ((CoverView)sender).FollowFinale()));

    public static readonly DependencyProperty RoundingProperty = DependencyProperty.Register(
        nameof(Rounding),
        typeof(double),
        typeof(CoverView),
        new PropertyMetadata(6.0, (sender, _) => ((CoverView)sender).InvalidateArrange()));

    public static readonly DependencyProperty FallbackProperty = DependencyProperty.Register(
        nameof(Fallback),
        typeof(UIElement),
        typeof(CoverView),
        new PropertyMetadata(null, (sender, change) => ((CoverView)sender).PlaceFallback((UIElement?)change.OldValue)));

    // Loaded before it comes into view, this far from it.
    private const double Nearness = 400;
    // The names of _size: how tall the whole drawing is, how much of it shows from the bottom, and the share of that in color.
    private const string Whole = "Whole";
    private const string Shown = "Shown";
    private const string Share = "Share";

    private readonly CoverLayer _grey = new();
    private readonly CoverLayer _colored = new();
    private readonly Compositor _compositor;
    private readonly CompositionPropertySet _size;
    private readonly RectangleClip _corners;
    // How long the loop is playing, which the player doesn't say.
    private readonly Stopwatch _clock = new();
    // Where the edge of the colors is, or is going to, and until it gets there.
    private double _edgeShare;
    private Task _rise = Task.CompletedTask;
    private CoverStage? _stage;
    private CoverFeed? _feed;
    private CoverState? _files;
    private CoverPicture? _drawn;
    // What it is on its way to, which its files or the color still going up may keep waiting.
    private CoverPicture? _wanted;
    private bool _isShownFollowed;
    private bool _isNear;
    private bool _isOnScreen;
    private bool _isMissing;
    // Asked for and not at its end yet, which a cover that isn't drawn or is out of view keeps waiting.
    private bool _isFinaleDue;
    private bool _isPlayingFinale;
    private bool _hasPlayedFinale;
    // What was waited for belongs to the cover before when this moved on.
    private int _version;

    public CoverView()
    {
        IsHitTestVisible = false;
        Children.Add(_grey.Player);
        Children.Add(_colored.Player);
        _compositor = ElementCompositionPreview.GetElementVisual(this).Compositor;
        _size = _compositor.CreatePropertySet();
        foreach (var name in new[] { Whole, Shown, Share }) _size.InsertScalar(name, 0);
        // Written there, so the edge follows a cover whose height is animated.
        var edge = _compositor.CreateInsetClip();
        var inset = _compositor.CreateExpressionAnimation($"size.{Whole} - size.{Share} * size.{Shown}");
        inset.SetReferenceParameter("size", _size);
        edge.StartAnimation(nameof(InsetClip.TopInset), inset);
        _corners = _compositor.CreateRectangleClip();
        ElementCompositionPreview.GetElementVisual(_colored.Player).Clip = edge;
        ElementCompositionPreview.GetElementVisual(this).Clip = _corners;
        Loaded += (_, _) => Join();
        Unloaded += (_, _) => Leave();
        EffectiveViewportChanged += OnViewportChanged;
    }

    /// <summary>What <see cref="IsAvailable"/> or <see cref="HasFailed"/> says is another.</summary>
    public event Action? AvailabilityChanged;

    /// <summary>
    /// The finale asked for with <see cref="IsFinalePlaying"/> was shown to its end, or its last picture was where nothing
    /// moves. It never comes for a cover that isn't drawn or is out of view.
    /// </summary>
    public event Action? FinaleEnded;

    /// <summary>The id of its book in the shared code, like "GEN".</summary>
    public string Book { get => (string)GetValue(BookProperty); set => SetValue(BookProperty, value); }

    public CoverKind Kind { get => (CoverKind)GetValue(KindProperty); set => SetValue(KindProperty, value); }

    /// <summary>The chapters read, from 0 to 1. A change made out of view is only drawn once it is back in it.</summary>
    public double ReadShare { get => (double)GetValue(ReadShareProperty); set => SetValue(ReadShareProperty, value); }

    /// <summary>Whether the finale was seen: until then nothing of it shows.</summary>
    public bool IsFinaleVisible { get => (bool)GetValue(IsFinaleVisibleProperty); set => SetValue(IsFinaleVisibleProperty, value); }

    /// <summary>
    /// Asks for the finale, once each time it turns true: the whole cover takes its colors, the loop runs to its end and the
    /// finale plays, after which it stays as finished. Back to false while it plays, it goes straight to its last picture, and
    /// one still waiting is no longer asked for.
    /// </summary>
    public bool IsFinalePlaying { get => (bool)GetValue(IsFinalePlayingProperty); set => SetValue(IsFinalePlayingProperty, value); }

    public double Rounding { get => (double)GetValue(RoundingProperty); set => SetValue(RoundingProperty, value); }

    /// <summary>What shows in its place when there is no such cover.</summary>
    public UIElement? Fallback { get => (UIElement?)GetValue(FallbackProperty); set => SetValue(FallbackProperty, value); }

    /// <summary>Whether there is such a cover: true once it was drawn, and null until it is known.</summary>
    public bool? IsAvailable
    {
        get;
        private set
        {
            if (field == value) return;
            field = value;
            AvailabilityChanged?.Invoke();
        }
    }

    /// <summary>Whether its files are there and can't be drawn. False while they are only on their way, or there are none.</summary>
    public bool HasFailed
    {
        get;
        private set
        {
            if (field == value) return;
            field = value;
            AvailabilityChanged?.Invoke();
        }
    }

    /// <summary>Stops it at the picture it is in. Its colors still follow the chapters read.</summary>
    public bool IsPaused
    {
        get;
        set
        {
            if (field == value) return;
            field = value;
            PlayOrPause();
            StartFinale();
        }
    }

    /// <summary>
    /// How far past the edge of the view it was moved by a host that moves only its drawing, which the layout doesn't tell.
    /// Zero or less while it is in view.
    /// </summary>
    public double DistanceFromView
    {
        get;
        set
        {
            var before = (IsNear, IsInView);
            field = value;
            if (before != (IsNear, IsInView)) Update();
        }
    }

    private bool IsNear => _isNear && DistanceFromView < Nearness;

    private bool IsInView => _isOnScreen && DistanceFromView <= 0 && _stage is { IsShown: true };

    private bool IsPlaying => IsInView && !IsPaused;

    private double Ratio => Kind switch
    {
        CoverKind.BOOK => 600.0 / 400,
        CoverKind.BOOK_HEADER => 480.0 / 640,
        _ => 360.0 / 640,
    };

    /// <summary>
    /// Follows how much of the drawing shows, from its bottom, for a cover cut from outside: its colors are a share of what
    /// is seen. Null goes back to its own height.
    /// </summary>
    public void FollowShown(ExpressionAnimation? shown)
    {
        _isShownFollowed = shown is not null;
        if (shown is not null)
        {
            _size.StartAnimation(Shown, shown);
            return;
        }
        _size.StopAnimation(Shown);
        _size.InsertScalar(Shown, (float)ActualHeight);
    }

    protected override Size MeasureOverride(Size availableSize)
    {
        var width = double.IsInfinity(availableSize.Width) ? 0 : availableSize.Width;
        var whole = new Size(width, width * Ratio);
        foreach (var child in Children) child.Measure(whole);
        return new Size(width, Math.Min(whole.Height, availableSize.Height));
    }

    protected override Size ArrangeOverride(Size finalSize)
    {
        var whole = new Size(finalSize.Width, finalSize.Width * Ratio);
        // At the bottom, where the scene is.
        var place = new Rect(new Point(0, finalSize.Height - whole.Height), whole);
        _grey.Player.Arrange(place);
        _colored.Player.Arrange(place);
        Fallback?.Arrange(new Rect(new Point(0, 0), finalSize));
        (_corners.Right, _corners.Bottom) = ((float)finalSize.Width, (float)finalSize.Height);
        var radius = new Vector2((float)Rounding);
        (_corners.TopLeftRadius, _corners.TopRightRadius) = (radius, radius);
        (_corners.BottomLeftRadius, _corners.BottomRightRadius) = (radius, radius);
        _size.InsertScalar(Whole, (float)whole.Height);
        if (!_isShownFollowed) _size.InsertScalar(Shown, (float)finalSize.Height);
        return finalSize;
    }

    private void FollowFinale()
    {
        _isFinaleDue = IsFinalePlaying;
        if (!IsFinalePlaying && _isPlayingFinale) StopFinale(hasPlayed: true);
        Update();
    }

    private void StartFinale()
    {
        if (!_isFinaleDue || _isPlayingFinale || !IsPlaying || Kind == CoverKind.SERIES) return;
        if (_drawn is not { } drawn || _files is not { Colored: { } colored }) return;
        if (_stage is { Moves: true })
        {
            _ = PlayFinaleAsync(drawn, colored);
            return;
        }
        // Only once its last picture is drawn, which the drawing on its way calls this again for.
        if (_drawn != _wanted) return;
        EndFinale();
        _ = DrawAsync();
    }

    private void EndFinale()
    {
        (_isFinaleDue, _hasPlayedFinale) = (false, true);
        FinaleEnded?.Invoke();
    }

    // A finished one only plays the finale again.
    private async Task PlayFinaleAsync(CoverPicture before, string colored)
    {
        var version = ++_version;
        _isPlayingFinale = true;
        try
        {
            var isDrawable = await _colored.LoadAsync(colored);
            if (version != _version) return;
            if (!isDrawable)
            {
                Fail();
                return;
            }
            if (before.ColoredShare < 1)
            {
                // From the same picture as the grey one, which stays under it until it is covered.
                if (!before.NeedsColors) _colored.Player.SetProgress(before.Segment.From);
                Rise(1);
            }
            // Also one a chapter just marked had started.
            await _rise;
            if (version != _version) return;
            _grey.Unload();
            // All colored now, so ending the finale early doesn't read the grey copy again only to let it go. And in the finale, or
            // one played again and ended early would pass for finished already, and go on from there.
            _drawn = new CoverPicture(CoverSegment.Finale, IsMoving: true, ColoredShare: 1);
            var loop = CoverSegment.Loop(Kind);
            if (before.Segment == loop)
            {
                var from = loop.At(_clock.Elapsed);
                await PlayOnceAsync(from, loop.To, CoverPicture.RateToFinale(loop.Length * (loop.To - from) / (loop.To - loop.From)));
                if (version != _version) return;
            }
            await PlayOnceAsync(CoverSegment.Finale.From, CoverSegment.Finale.To, rate: 1);
            if (version != _version) return;
            var finished = CoverPicture.Of(Kind, readShare: 1, isFinaleVisible: true, canMove: true);
            (_drawn, _wanted) = (finished, finished);
            Play(finished);
            EndFinale();
        }
        finally
        {
            if (version == _version)
            {
                _isPlayingFinale = false;
                Update();
            }
        }
    }

    // Out of view it waits, and the finale isn't lost.
    private Task PlayOnceAsync(double from, double to, double rate)
    {
        var play = _colored.PlayOnceAsync(from, to, rate);
        PlayOrPause();
        return play;
    }

    private void StopFinale(bool hasPlayed)
    {
        _hasPlayedFinale = hasPlayed;
        if (!_isPlayingFinale) return;
        _isPlayingFinale = false;
        _wanted = null;
        _version++;
    }

    private void TakeShare()
    {
        // A chapter was unmarked, so the finale is to be earned again.
        if (ReadShare < 1)
        {
            _isFinaleDue = false;
            StopFinale(hasPlayed: false);
        }
        Update();
    }

    private void Join()
    {
        if (_stage is not null) return;
        for (DependencyObject? parent = this; parent is not null && _stage is null; parent = VisualTreeHelper.GetParent(parent))
        {
            _stage = (parent as ICoverHost)?.Covers;
        }
        if (_stage is not null) _stage.Changed += OnStageChanged;
        Update();
    }

    private void Leave()
    {
        // One taken out and put back at once, as a list does with its first cell, hears that it left after it is back.
        if (IsLoaded) return;
        if (_stage is not null) _stage.Changed -= OnStageChanged;
        _stage = null;
        Release();
    }

    private void OnStageChanged()
    {
        // The files came from a process that is gone.
        if (_feed is not null && _feed.Bridge != _stage?.Bridge) Release();
        Update();
    }

    private void OnViewportChanged(FrameworkElement sender, EffectiveViewportChangedEventArgs args)
    {
        var view = args.EffectiveViewport;
        var isOnScreen = view is { Width: > 0, Height: > 0 }
            && view.Left < ActualWidth && view.Right > 0 && view.Top < ActualHeight && view.Bottom > 0;
        var isNear = isOnScreen || Math.Max(args.BringIntoViewDistanceX, args.BringIntoViewDistanceY) < Nearness;
        if ((isNear, isOnScreen) == (_isNear, _isOnScreen)) return;
        (_isNear, _isOnScreen) = (isNear, isOnScreen);
        Update();
    }

    private void ShowOther()
    {
        Clear();
        // What was asked for is asked of this one now.
        _isFinaleDue = IsFinalePlaying;
        HasFailed = false;
        IsAvailable = null;
        InvalidateMeasure();
        Update();
    }

    private void Update()
    {
        // A series' cover standing still is the picture its page already has, which isn't worth the files.
        var isWanted = Kind != CoverKind.SERIES || _stage is { Moves: true };
        if (!IsNear || Book == "" || !isWanted || _stage is not { Bridge: { } bridge })
        {
            Release();
            return;
        }
        // The animations were turned off meanwhile: straight to the picture it ends in.
        if (_isPlayingFinale && _stage is { Moves: false }) StopFinale(hasPlayed: true);
        _feed ??= new CoverFeed(bridge, Take);
        _ = _feed.ShowAsync(Book, Kind);
        _ = DrawAsync();
        StartFinale();
    }

    private void Take(CoverState files)
    {
        if (files == _files) return;
        Clear();
        _files = files;
        // Not once they are drawn: a finale asked for meanwhile waits for them, as they may be good.
        HasFailed = false;
        ShowMissing(files.Colored is null);
        _ = DrawAsync();
    }

    private async Task DrawAsync()
    {
        if (_files is not { Colored: { } colored } files || _stage is not { } stage || _isMissing) return;
        if (_isPlayingFinale || _drawn is not null && !IsInView)
        {
            PlayOrPause();
            return;
        }
        // Where nothing moves, a finale that is due is only its last picture.
        var isFinished = IsFinaleVisible || _hasPlayedFinale || _isFinaleDue && !stage.Moves;
        var picture = CoverPicture.Of(Kind, ReadShare, isFinished, stage.Moves);
        if (picture == _wanted)
        {
            PlayOrPause();
            return;
        }
        _wanted = picture;
        var version = ++_version;
        var isGreyNew = !_grey.IsLoaded;
        var isColoredNew = !_colored.IsLoaded;
        // Under the colors until they are up, also when they reach the top.
        var needsGrey = picture.NeedsGrey || _drawn is { NeedsGrey: true };
        var loads = new List<Task<bool>>();
        if (needsGrey && files.Grey is { } grey) loads.Add(_grey.LoadAsync(grey));
        if (picture.NeedsColors) loads.Add(_colored.LoadAsync(colored));
        var isDrawable = (await Task.WhenAll(loads)).All(isLoaded => isLoaded);
        if (version != _version) return;
        if (!isDrawable)
        {
            Fail();
            return;
        }
        var before = _drawn;
        _drawn = picture;
        // Both from the start whenever one joins the other, so they always show the same picture.
        var hasNewLayer = isGreyNew && _grey.IsLoaded || isColoredNew && _colored.IsLoaded;
        if (hasNewLayer || before?.Segment != picture.Segment || before?.IsMoving != picture.IsMoving) Play(picture);
        PlayOrPause();
        if (before is not null && stage.Moves) Rise(picture.ColoredShare);
        else PlaceEdge(picture.ColoredShare);
        // Last, since a page may lay itself out again when it hears it.
        IsAvailable = true;
        StartFinale();
        await _rise;
        // All covered: one drawing less to move.
        if (version == _version && !picture.NeedsGrey) _grey.Unload();
    }

    private void Play(CoverPicture picture)
    {
        foreach (var layer in new[] { _grey, _colored }.Where(layer => layer.IsLoaded))
        {
            if (picture.IsMoving) layer.Repeat(picture.Segment);
            else layer.Player.SetProgress(picture.Segment.From);
        }
        _clock.Reset();
    }

    private void PlayOrPause()
    {
        foreach (var layer in new[] { _grey, _colored })
        {
            if (IsPlaying) layer.Player.Resume();
            else layer.Player.Pause();
        }
        if (IsPlaying && _drawn is { IsMoving: true }) _clock.Start();
        else _clock.Stop();
    }

    private void Rise(double to)
    {
        if (_edgeShare == to) return;
        var length = CoverPicture.RiseBetween(_edgeShare, to);
        var rise = _compositor.CreateScalarKeyFrameAnimation();
        _edgeShare = to;
        rise.InsertKeyFrame(1, (float)to);
        rise.Duration = length;
        _size.StartAnimation(Share, rise);
        _rise = Task.Delay(length);
    }

    private void PlaceEdge(double share)
    {
        _edgeShare = share;
        // There already: nothing waits for a rise it stopped, or for one of the cover before.
        _rise = Task.CompletedTask;
        _size.StopAnimation(Share);
        _size.InsertScalar(Share, (float)share);
    }

    private void PlaceFallback(UIElement? before)
    {
        if (before is not null) Children.Remove(before);
        if (Fallback is null) return;
        Children.Insert(0, Fallback);
        ShowMissing(_isMissing);
    }

    private void ShowMissing(bool isMissing)
    {
        _isMissing = isMissing;
        if (isMissing) IsAvailable = false;
        if (Fallback is not null) Fallback.Visibility = Visible.When(isMissing);
    }

    private void Fail()
    {
        Clear();
        ShowMissing(true);
        // Last, so who hears it finds the cover gone already.
        HasFailed = true;
    }

    private void Release()
    {
        if (_feed is null) return;
        Clear();
        _ = _feed.CloseAsync();
        _feed = null;
        // HasFailed stays as last read: a card far from the view has no files, and a finale asked for there would wait unseen.
    }

    private void Clear()
    {
        _version++;
        (_files, _drawn, _wanted) = (null, null, null);
        (_isPlayingFinale, _hasPlayedFinale) = (false, false);
        ShowMissing(false);
        _grey.Unload();
        _colored.Unload();
    }
}
