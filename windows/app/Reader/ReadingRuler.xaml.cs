using BiblePlanner.Client.Localization;
using BiblePlanner.Client.Reader;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Automation.Peers;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Controls.Primitives;
using Microsoft.UI.Xaml.Input;
using Windows.System;

namespace BiblePlanner.App.Reader;

/// <summary>Dims the text but a band of a few lines, which goes with the mouse, or by its handle.</summary>
public sealed partial class ReadingRuler : UserControl
{
    private readonly RulerBand _band = new();
    private AppStrings? _strings;
    private RulerState? _state;
    private double _lift;

    public ReadingRuler()
    {
        InitializeComponent();
        Visibility = Visibility.Collapsed;
        SizeChanged += (_, _) => Place();
        Line.SizeChanged += (_, _) => Place();
        Bar.SizeChanged += (_, _) =>
        {
            Place();
            ReserveChanged?.Invoke();
        };
    }

    /// <summary>What its buttons take of the end of the text changed.</summary>
    public event Action? ReserveChanged;

    /// <summary>The room its buttons take at the end of the text, and none while it is off.</summary>
    public double Reserve => _state is null ? 0 : Bar.ActualHeight + 2 * Bar.Margin.Right;

    /// <summary>One line less or more.</summary>
    public event Action<int>? Stepped;

    public event Action? Closed;

    public void ApplyTexts(AppStrings strings)
    {
        _strings = strings;
        AutomationProperties.SetName(Handle, strings.Get("read_ruler_handle"));
        Labels.Set(ShrinkButton, strings.Get("read_ruler_decrease_height"));
        Labels.Set(GrowButton, strings.Get("read_ruler_increase_height"));
        Labels.Set(CloseButton, strings.Get("read_dismiss_ruler"));
        ShowLines();
    }

    /// <param name="state">Null to take it away.</param>
    public void Show(RulerState? state, ReaderStyle style)
    {
        if (_state is null) _band.Reset();
        _state = state;
        (Line.FontSize, Line.LineHeight) = (style.FontSize, style.LineHeight);
        Visibility = Visible.With(state);
        if (state is null) return;
        ShowLines();
        // One that is turned off takes the focus with it, to who knows where, so the other one gets it first.
        (ShrinkButton.IsEnabled, GrowButton.IsEnabled) = (state.CanShrink || ShrinkButton.IsEnabled, state.CanGrow || GrowButton.IsEnabled);
        if (!state.CanShrink && ShrinkButton.FocusState != FocusState.Unfocused) GrowButton.Focus(ShrinkButton.FocusState);
        if (!state.CanGrow && GrowButton.FocusState != FocusState.Unfocused) ShrinkButton.Focus(GrowButton.FocusState);
        (ShrinkButton.IsEnabled, GrowButton.IsEnabled) = (state.CanShrink, state.CanGrow);
        Place();
    }

    /// <summary>Keeps its buttons over what the page has at its end.</summary>
    public void Lift(double height)
    {
        _lift = height;
        Bar.Margin = Bar.Margin with { Bottom = Bar.Margin.Right + height };
        Place();
    }

    /// <param name="pointer">How far down the text the mouse is.</param>
    public void Follow(double pointer)
    {
        if (_state is null) return;
        _band.Follow(pointer);
        Place();
    }

    private void ShowLines()
    {
        if (_state is not { } state) return;
        var text = _strings?.GetPlural("read_ruler_lines", state.Lines) ?? "";
        if (text == LinesText.Text) return;
        LinesText.Text = text;
        // A live region is only read when told it changed.
        FrameworkElementAutomationPeer.FromElement(LinesText)?.RaiseAutomationEvent(AutomationEvents.LiveRegionChanged);
    }

    private void Place()
    {
        if (_state is not { } state) return;
        _band.Measure(state.Lines, Line.ActualHeight, ActualHeight, Reserve + _lift);
        Above.Height = _band.Top;
        Below.Height = Math.Max(0, ActualHeight - _band.Top - _band.Height);
        Handle.Margin = Handle.Margin with { Top = Math.Max(0, _band.Top + (_band.Height - Handle.Height) / 2) };
    }

    private void Move(double distance)
    {
        _band.Move(distance);
        Place();
    }

    private void OnHandleDragged(object sender, DragDeltaEventArgs e) => Move(e.VerticalChange);

    private void OnHandleKey(object sender, KeyRoutedEventArgs e)
    {
        if (e.Key is not (VirtualKey.Up or VirtualKey.Down)) return;
        e.Handled = true;
        Move(e.Key == VirtualKey.Up ? -Line.ActualHeight : Line.ActualHeight);
    }

    private void OnShrinkClick(object sender, RoutedEventArgs e) => Stepped?.Invoke(-1);

    private void OnGrowClick(object sender, RoutedEventArgs e) => Stepped?.Invoke(1);

    private void OnCloseClick(object sender, RoutedEventArgs e) => Closed?.Invoke();
}
