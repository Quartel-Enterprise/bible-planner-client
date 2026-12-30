using BiblePlanner.Client.App;
using BiblePlanner.Client.Legal;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;
using Windows.Foundation;

namespace BiblePlanner.App.Legal;

/// <summary>The privacy policy or the terms, as the site has them.</summary>
public sealed partial class LegalPage : UserControl, IRoutePage
{
    private const double SectionMargin = 16;
    // Once: a newer text taking the place of the saved one keeps the reader where they are.
    private bool _isFocusShown;
    private readonly TextFocus _textFocus;

    public LegalPage(Func<object, Task> send, AppTexts texts)
    {
        Model = new LegalPageModel(send);
        InitializeComponent();
        _textFocus = new TextFocus(this, Scroller, TextFocusLine, () => Model.Title);
        ApplyTexts(texts);
        Model.PropertyChanged += (_, change) =>
        {
            if (change.PropertyName == nameof(Model.Blocks)) DrawBlocks();
        };
    }

    public LegalPageModel Model { get; }

    public void ApplyTexts(AppTexts texts)
    {
        AutomationProperties.SetName(LoadingRing, texts.Strings.Get("windows_loading"));
        FailedTitle.Text = texts.Strings.Get("legal_load_failed_title");
        FailedBody.Text = texts.Strings.Get("legal_load_failed_body");
        RetryButton.Content = texts.Strings.Get("legal_retry");
        Model.UpdateTexts(texts);
        _textFocus.Rename();
    }

    public async void Handle(LegalAction action)
    {
        if (action.Type == LegalAction.ScrollTo) ScrollTo(action.Block, disableAnimation: false);
        // An address to write to, which no browser opens, or a page.
        else if (action.Url is { } url && url.StartsWith("mailto:", StringComparison.OrdinalIgnoreCase)) await Browser.WriteEmailAsync(url);
        else await Browser.OpenAsync(action.Url);
    }

    public void Leave()
    {
    }

    public bool FocusText() => _textFocus.TakeBack();

    public Task GoBackAsync() => Model.GoBackAsync();

    private void DrawBlocks()
    {
        Body.Children.Clear();
        foreach (var block in Model.Blocks) Body.Children.Add(LegalBlocks.Create(block, link => _ = Model.OpenLinkAsync(link)));
        ShowFocus();
        if (Model.Blocks.Count > 0) _textFocus.WantOnce();
    }

    // Again once the page has a size, before which there is no place to scroll to.
    private void OnSizeChanged(object sender, SizeChangedEventArgs e) => ShowFocus();

    private void ShowFocus()
    {
        if (_isFocusShown || Body.Children.Count == 0 || Scroller.ViewportHeight <= 0) return;
        _isFocusShown = true;
        if (Model.Focus is { } focus) ScrollTo(focus, disableAnimation: true);
    }

    private void ScrollTo(int? block, bool disableAnimation)
    {
        Scroller.UpdateLayout();
        var top = block is { } index && index < Body.Children.Count
            ? Body.Children[index].TransformToVisual(Column).TransformPoint(new Point(0, 0)).Y - SectionMargin
            : 0;
        Scroller.ChangeView(null, Math.Max(top, 0), null, disableAnimation);
    }

    private async void OnRetryClick(object sender, RoutedEventArgs e) => await Model.RetryAsync();
}
