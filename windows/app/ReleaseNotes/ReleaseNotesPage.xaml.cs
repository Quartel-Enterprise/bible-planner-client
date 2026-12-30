using BiblePlanner.Client.App;
using BiblePlanner.Client.ReleaseNotes;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.ReleaseNotes;

/// <summary>What changed in each version of the app.</summary>
public sealed partial class ReleaseNotesPage : UserControl, IRoutePage
{
    private readonly TextFocus _textFocus;

    public ReleaseNotesPage(Func<object, Task> send, AppTexts texts)
    {
        Model = new ReleaseNotesPageModel(send);
        InitializeComponent();
        _textFocus = new TextFocus(this, Scroller, TextFocusLine, () => PageTitle.Text);
        ApplyTexts(texts);
        Model.PropertyChanged += (_, change) =>
        {
            if (change.PropertyName == nameof(Model.Tabs)) FillTabs();
            if (change.PropertyName == nameof(Model.IsLoading) && !Model.IsLoading) _textFocus.WantOnce();
            if (change.PropertyName != nameof(Model.TabIndex)) return;
            SelectTab();
            Scroller.ChangeView(null, 0, null, disableAnimation: true);
        };
    }

    public ReleaseNotesPageModel Model { get; }

    public void ApplyTexts(AppTexts texts)
    {
        AutomationProperties.SetName(LoadingRing, texts.Strings.Get("windows_loading"));
        PageTitle.Text = texts.Strings.Get("release_notes_title");
        AllButton.Content = texts.Strings.Get("release_notes_view_all_github");
        Model.UpdateTexts(texts);
        _textFocus.Rename();
    }

    public void Leave()
    {
    }

    public bool FocusText() => _textFocus.TakeBack();

    public Task GoBackAsync() => Model.GoBackAsync();

    private void FillTabs()
    {
        TabBar.Items.Clear();
        foreach (var tab in Model.Tabs) TabBar.Items.Add(new SelectorBarItem { Text = tab });
        SelectTab();
    }

    private void SelectTab() => TabBar.SelectedItem = Model.TabIndex >= 0 && Model.TabIndex < TabBar.Items.Count
        ? TabBar.Items[Model.TabIndex]
        : null;

    private async void OnTabChanged(SelectorBar sender, SelectorBarSelectionChangedEventArgs args) =>
        await Model.SelectTabAsync(sender.SelectedItem is { } item ? sender.Items.IndexOf(item) : -1);

    private async void OnAllClick(object sender, RoutedEventArgs e) => await Model.OpenAllAsync();

    private async void OnOpenClick(object sender, RoutedEventArgs e) =>
        await Model.OpenAsync((ReleaseModel)((Button)sender).Tag);
}
