using BiblePlanner.Client;
using BiblePlanner.Client.App;
using BiblePlanner.Client.EditProfile;
using BiblePlanner.Client.Localization;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Controls.Primitives;
using Microsoft.UI.Xaml.Input;
using Microsoft.UI.Xaml.Media;
using Microsoft.UI.Xaml.Media.Imaging;
using Windows.Foundation;
using Windows.System;

namespace BiblePlanner.App.EditProfile;

/// <summary>Frames the profile's photo in its circle: dragged, zoomed, mirrored and turned.</summary>
public sealed partial class CropPhotoPage : UserControl, IRoutePage
{
    // As on the other apps.
    private const double LargestCircle = 360;
    private const double CircleShare = 0.9;
    private const double KeyStep = 10;
    // How much a notch of the wheel, 120 units, zooms.
    private const double WheelZoomRate = 0.2 / 120;

    private readonly Func<object, Task> _send;
    private readonly LeaveOnce _leave;
    // Runs while the slider moves: it leads then, and an answer to an earlier zoom must not pull it back.
    private readonly DispatcherTimer _zooming = new() { Interval = TimeSpan.FromMilliseconds(400) };
    private CropPhotoState? _state;
    private double _diameter;
    private bool _isUpdating;

    public CropPhotoPage(Func<object, Task> send, AppTexts texts)
    {
        _send = send;
        _leave = new LeaveOnce(send, CropPhotoEvents.Cancel, TimeProvider.System);
        InitializeComponent();
        _zooming.Tick += (_, _) =>
        {
            _zooming.Stop();
            ShowPhoto();
        };
        ApplyTexts(texts);
        ShowPhoto();
    }

    public void ApplyTexts(AppTexts texts)
    {
        var strings = texts.Strings;
        AutomationProperties.SetName(LoadingRing, strings.Get("windows_loading"));
        PageTitle.Text = strings.Get("edit_profile_crop_title");
        Hint.Text = strings.Get("edit_profile_crop_hint");
        AutomationProperties.SetName(Area, Hint.Text);
        AutomationProperties.SetName(ZoomSlider, strings.Get("windows_zoom"));
        FlipHorizontalButton.Content = strings.Get("edit_profile_crop_flip_horizontal");
        FlipVerticalButton.Content = strings.Get("edit_profile_crop_flip_vertical");
        RotateButton.Content = strings.Get("edit_profile_crop_rotate");
        ConfirmButton.Content = strings.Get("edit_profile_crop_confirm");
        CancelButton.Content = strings.Get("edit_profile_cancel");
    }

    public void Update(CropPhotoState state)
    {
        if (state.IsLoaded && Photo.Source is null) Photo.Source = new BitmapImage(new Uri(state.Path));
        _state = state;
        ShowPhoto();
    }

    public void Leave()
    {
        _zooming.Stop();
        // Or the file couldn't be deleted.
        Photo.Source = null;
        if (_state is { } state) PhotoFile.Delete(state.Path);
    }

    public Task GoBackAsync() => _leave.LeaveAsync();

    private void ShowPhoto()
    {
        var isLoaded = _state?.IsLoaded == true;
        LoadingRing.IsActive = !isLoaded;
        Control[] controls = [ZoomSlider, FlipHorizontalButton, FlipVerticalButton, RotateButton, ConfirmButton];
        foreach (var control in controls) control.IsEnabled = isLoaded;
        if (!isLoaded || _state is not { } state) return;
        _isUpdating = true;
        (ZoomSlider.Minimum, ZoomSlider.Maximum) = (state.MinZoom, state.MaxZoom);
        if (!_zooming.IsEnabled) ZoomSlider.Value = state.Zoom;
        _isUpdating = false;
        if (_diameter <= 0) return;
        (Photo.Width, Photo.Height) = state.SizeIn(_diameter);
        Canvas.SetLeft(Photo, (Area.ActualWidth - Photo.Width) / 2);
        Canvas.SetTop(Photo, (Area.ActualHeight - Photo.Height) / 2);
        (Placement.ScaleX, Placement.ScaleY) = (state.Zoom * state.ScaleX, state.Zoom * state.ScaleY);
        Placement.Rotation = state.Rotation;
        (Placement.TranslateX, Placement.TranslateY) = (state.OffsetX, state.OffsetY);
    }

    private async void OnAreaSizeChanged(object sender, SizeChangedEventArgs e)
    {
        var (width, height) = (e.NewSize.Width, e.NewSize.Height);
        _diameter = Math.Max(0, Math.Min(Math.Min(width, height) * CircleShare, LargestCircle));
        Frame.Clip = new RectangleGeometry { Rect = new Rect(0, 0, width, height) };
        ShadeArea.Rect = new Rect(0, 0, width, height);
        ShadeCircle.Center = new Point(width / 2, height / 2);
        ShadeCircle.RadiusX = ShadeCircle.RadiusY = _diameter / 2;
        Circle.Width = Circle.Height = _diameter;
        ShowPhoto();
        if (_diameter > 0) await _send(CropPhotoEvents.Measure(_diameter));
    }

    private Task MoveAsync(double x, double y, double zoomChange) =>
        _state?.IsLoaded == true ? _send(CropPhotoEvents.Move(x, y, zoomChange)) : Task.CompletedTask;

    private async void OnAreaDragged(object sender, ManipulationDeltaRoutedEventArgs e) =>
        await MoveAsync(e.Delta.Translation.X, e.Delta.Translation.Y, e.Delta.Scale);

    private async void OnAreaWheel(object sender, PointerRoutedEventArgs e)
    {
        e.Handled = true;
        await MoveAsync(0, 0, Math.Exp(e.GetCurrentPoint(Area).Properties.MouseWheelDelta * WheelZoomRate));
    }

    private async void OnAreaKeyDown(object sender, KeyRoutedEventArgs e)
    {
        (double X, double Y)? step = e.Key switch
        {
            VirtualKey.Left => (-KeyStep, 0),
            VirtualKey.Right => (KeyStep, 0),
            VirtualKey.Up => (0, -KeyStep),
            VirtualKey.Down => (0, KeyStep),
            _ => null,
        };
        if (step is not { } move) return;
        e.Handled = true;
        await MoveAsync(move.X, move.Y, 1);
    }

    private async void OnZoomChanged(object sender, RangeBaseValueChangedEventArgs e)
    {
        if (_isUpdating || _state?.IsLoaded != true) return;
        _zooming.Stop();
        _zooming.Start();
        await _send(CropPhotoEvents.Zoom(e.NewValue));
    }

    private async void OnPhotoFailed(object sender, ExceptionRoutedEventArgs e)
    {
        AppLog.Write($"The picked photo didn't show: {e.ErrorMessage}");
        await _send(CropPhotoEvents.FailToDecode);
    }

    private async void OnFlipHorizontalClick(object sender, RoutedEventArgs e) => await _send(CropPhotoEvents.FlipHorizontal);

    private async void OnFlipVerticalClick(object sender, RoutedEventArgs e) => await _send(CropPhotoEvents.FlipVertical);

    private async void OnRotateClick(object sender, RoutedEventArgs e) => await _send(CropPhotoEvents.Rotate);

    private async void OnConfirmClick(object sender, RoutedEventArgs e) => await _send(CropPhotoEvents.Confirm);

    private async void OnCancelClick(object sender, RoutedEventArgs e) => await _leave.LeaveAsync();
}
