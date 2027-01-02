using BiblePlanner.App.Connection;
using BiblePlanner.App.Dialogs;
using BiblePlanner.App.Help;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Chat;
using BiblePlanner.Client.Connection;
using BiblePlanner.Client.Help;
using BiblePlanner.Client.Localization;
using Microsoft.UI.Input;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Input;
using Windows.System;
using Windows.UI.Core;

namespace BiblePlanner.App.Chat;

/// <summary>The chat about a reading, with the other conversations beside it or, on a narrow window, over it.</summary>
public sealed partial class ChatPage : UserControl, IRoutePage
{
    private const double PaneBesideWidth = 900;
    // How near the end still counts as being there.
    private const double EndMargin = 40;

    private readonly DialogQueue _dialogs;
    private readonly Action<AiReport, AiReportStep> _tellReport;
    private AppStrings _strings;
    private RouteDialog? _dialog;
    private MenuFlyout? _menu;
    private readonly FailurePresence _presence;
    private double _knownHeight;
    // An answer being written keeps the end in view, unless the person went up to read.
    private bool _isFollowing = true;

    public ChatPage(Func<object, Task> send, DialogQueue dialogs, Action<AiReport, AiReportStep> tellReport, AppTexts texts)
    {
        (_dialogs, _tellReport, _strings) = (dialogs, tellReport, texts.Strings);
        Model = new ChatPageModel(send, TimeProvider.System);
        InitializeComponent();
        ApplyTexts(texts);
        SizeChanged += (_, size) => ApplyLayout(size.NewSize.Width >= PaneBesideWidth);
        // One left open over the chat closes by itself once it is beside it, where nothing could open it again.
        Split.PaneClosing += (_, closing) => closing.Cancel = Split.DisplayMode == SplitViewDisplayMode.Inline;
        Model.PropertyChanged += (_, change) =>
        {
            switch (change.PropertyName)
            {
                // Not while the box has the same text, which setting it again would move the cursor of.
                case nameof(Model.Input) when !Model.IsInputText(InputBox.Text):
                    InputBox.Text = Model.Input;
                    InputBox.SelectionStart = InputBox.Text.Length;
                    break;
                case nameof(Model.FailureTitle):
                    FailureBar.IsOpen = Model.FailureTitle != "";
                    break;
                case nameof(Model.Cause):
                    ExplainButton.Visibility = Visible.When(Model.Cause is not null);
                    var isRetriedOnReturn = Model.Cause is { } why && ConnectionTexts.IsRetriedOnReturn(why);
                    _presence!.Set(Model.Cause, isCostly: true, retries: true, isRetriedOnReturn);
                    break;
                case nameof(Model.LaterSuggestions):
                    FillSuggestions();
                    break;
                // One's own question, or another conversation, is read from its end.
                case nameof(Model.IsAnswering) when Model.IsAnswering:
                case nameof(Model.ConversationId):
                    _isFollowing = true;
                    ScrollToEnd();
                    break;
            }
        };
        Loaded += (_, _) => InputBox.Focus(FocusState.Programmatic);
        ExplainButton.Visibility = Visibility.Collapsed;
        _presence = new FailurePresence(this, () => _ = Model.RetryAsync());
    }

    public ChatPageModel Model { get; }

    public static HorizontalAlignment SideOf(bool isFromUser) => isFromUser ? HorizontalAlignment.Right : HorizontalAlignment.Left;

    public void ApplyTexts(AppTexts texts)
    {
        _strings = texts.Strings;
        PageTitle.Text = _strings.Get("chat_title");
        NewText.Text = _strings.Get("chat_new");
        AutomationProperties.SetName(NewButton, _strings.Get("chat_new_conversation"));
        HistoryTitle.Text = _strings.Get("chat_conversations");
        AutomationProperties.SetName(HistoryButton, HistoryTitle.Text);
        ToolTipService.SetToolTip(HistoryButton, HistoryTitle.Text);
        SearchBox.PlaceholderText = _strings.Get("chat_search_conversations");
        AutomationProperties.SetName(SearchBox, SearchBox.PlaceholderText);
        ThinkingText.Text = _strings.Get("chat_thinking");
        RetryButton.Content = _strings.Get("chat_retry");
        ExplainButton.Content = _strings.Get("connection_understand");
        SuggestionsTitle.Text = _strings.Get("chat_suggestions_label");
        var send = _strings.Get("chat_send");
        AutomationProperties.SetName(SendButton, send);
        ToolTipService.SetToolTip(SendButton, send);
        Model.UpdateTexts(texts);
    }

    public void Handle(ChatAction action)
    {
        if (action.Type == ChatAction.ScrollToEnd && _isFollowing) ScrollToEnd();
    }

    public void Leave()
    {
        _menu?.Hide();
        _dialog?.Dismiss();
    }

    public Task GoBackAsync()
    {
        if (Split is not { DisplayMode: SplitViewDisplayMode.Overlay, IsPaneOpen: true }) return Model.GoBackAsync();
        Split.IsPaneOpen = false;
        return Task.CompletedTask;
    }

    private void ApplyLayout(bool isBeside)
    {
        var mode = isBeside ? SplitViewDisplayMode.Inline : SplitViewDisplayMode.Overlay;
        HistoryButton.Visibility = Visible.WhenNot(isBeside);
        if (Split.DisplayMode == mode && Split.IsPaneOpen == isBeside) return;
        // One opened over the chat stays while the window changes a little.
        if (Split.DisplayMode == mode && !isBeside) return;
        Split.DisplayMode = mode;
        Split.IsPaneOpen = isBeside;
    }

    private void CloseOverlay()
    {
        if (Split.DisplayMode == SplitViewDisplayMode.Overlay) Split.IsPaneOpen = false;
    }

    private void FillSuggestions()
    {
        SuggestionsMenu.Items.Clear();
        foreach (var suggestion in Model.LaterSuggestions)
        {
            var item = new MenuFlyoutItem { Text = suggestion };
            item.Click += async (_, _) => await Model.AskAsync(suggestion);
            SuggestionsMenu.Items.Add(item);
        }
    }

    private void ScrollToEnd()
    {
        Scroller.UpdateLayout();
        Scroller.ChangeView(null, Scroller.ScrollableHeight, null, disableAnimation: true);
    }

    private void OnViewChanged(object? sender, ScrollViewerViewChangedEventArgs e)
    {
        var isAtEnd = Scroller.ScrollableHeight - Scroller.VerticalOffset < EndMargin;
        // The thread growing isn't the person leaving the end, though they may have come back to it.
        var hasGrown = Math.Abs(Scroller.ScrollableHeight - _knownHeight) > 0.5;
        _knownHeight = Scroller.ScrollableHeight;
        if (isAtEnd || !hasGrown) _isFollowing = isAtEnd;
    }

    private void OnThreadSizeChanged(object sender, SizeChangedEventArgs e)
    {
        if (_isFollowing) DispatcherQueue.TryEnqueue(ScrollToEnd);
    }

    private async void OnInputChanged(object sender, TextChangedEventArgs e) => await Model.ChangeInputAsync(InputBox.Text);

    private async void OnInputKeyDown(object sender, KeyRoutedEventArgs e)
    {
        if (e.Key != VirtualKey.Enter) return;
        // Shift starts another line.
        if (InputKeyboardSource.GetKeyStateForCurrentThread(VirtualKey.Shift).HasFlag(CoreVirtualKeyStates.Down)) return;
        e.Handled = true;
        await SendAsync();
    }

    private async void OnSendClick(object sender, RoutedEventArgs e)
    {
        InputBox.Focus(FocusState.Programmatic);
        await SendAsync();
    }

    private async Task SendAsync()
    {
        // What was typed last may not have been told yet.
        await Model.ChangeInputAsync(InputBox.Text);
        await Model.SendAsync();
    }

    private async void OnSuggestionClick(object sender, RoutedEventArgs e) => await Model.AskAsync((string)((Button)sender).Tag);

    private async void OnRetryClick(object sender, RoutedEventArgs e) => await Model.RetryAsync();

    private async void OnExplainClick(object sender, RoutedEventArgs e)
    {
        if (Model.Cause is { } cause && Connections.Center is { } center) await center.OpenTroubleAsync(cause);
    }

    private async void OnSubscribeClick(object sender, RoutedEventArgs e) => await Model.SubscribeAsync();

    private async void OnNewClick(object sender, RoutedEventArgs e)
    {
        CloseOverlay();
        InputBox.Focus(FocusState.Programmatic);
        await Model.StartConversationAsync();
    }

    private async void OnHistoryClick(object sender, RoutedEventArgs e)
    {
        Split.IsPaneOpen = true;
        await Model.OpenHistoryAsync();
    }

    private async void OnSearchChanged(AutoSuggestBox sender, AutoSuggestBoxTextChangedEventArgs args) =>
        await Model.SearchAsync(sender.Text);

    private async void OnConversationClick(object sender, RoutedEventArgs e)
    {
        CloseOverlay();
        await Model.OpenConversationAsync((ConversationModel)((Button)sender).Tag);
    }

    private void OnMoreClick(object sender, RoutedEventArgs e)
    {
        var button = (Button)sender;
        var conversation = (ConversationModel)button.Tag;
        var rename = new MenuFlyoutItem { Text = _strings.Get("chat_rename"), Icon = new FontIcon { Glyph = "\uE8AC" } };
        rename.Click += (_, _) => AskForName(conversation);
        var delete = new MenuFlyoutItem { Text = _strings.Get("chat_delete"), Icon = new FontIcon { Glyph = "\uE74D" } };
        delete.Click += (_, _) => AskToDelete(conversation);
        _menu = new MenuFlyout { Items = { rename, delete } };
        _menu.ShowAt(button);
    }

    private void OnReportClick(object sender, RoutedEventArgs e)
    {
        var message = (ChatMessageModel)((Button)sender).Tag;
        if (Model.ReportOf(message) is not { } report) return;
        _tellReport(report, AiReportStep.Clicked);
        Show(new ReportDialog(_strings, report, _tellReport, CloseDialogAsync));
    }

    private void AskForName(ConversationModel conversation)
    {
        var dialog = new NameDialog(
            _strings.Get("chat_rename"),
            "",
            _strings.Get("chat_rename"),
            _strings.Get("chat_confirm_rename"),
            _strings.Get("chat_cancel"),
            async title =>
            {
                await CloseDialogAsync();
                await Model.RenameAsync(conversation, title);
            },
            CloseDialogAsync);
        dialog.Start(conversation.Title);
        Show(dialog);
    }

    private void AskToDelete(ConversationModel conversation) => Show(new QuestionDialog(
        _strings.Get("chat_delete_confirmation"),
        conversation.Title,
        _strings.Get("chat_delete"),
        _strings.Get("chat_cancel"),
        async () =>
        {
            await CloseDialogAsync();
            await Model.DeleteAsync(conversation);
        },
        CloseDialogAsync));

    private void Show(RouteDialog dialog)
    {
        _dialog = dialog;
        _dialogs.Show(dialog);
    }

    // The page's own dialogs have no entry in the back stack to close them, and one can't close while it is answering.
    private async Task CloseDialogAsync()
    {
        await Task.Yield();
        _dialog?.Dismiss();
        _dialog = null;
    }
}
