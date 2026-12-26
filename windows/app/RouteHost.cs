using System.Text.Json;
using BiblePlanner.App.Books;
using BiblePlanner.App.Days;
using BiblePlanner.App.Dialogs;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Books;
using BiblePlanner.Client.Bridge;
using BiblePlanner.Client.Days;
using BiblePlanner.Client.Dialogs;
using BiblePlanner.Client.Localization;
using BiblePlanner.Client.Navigation;
using BiblePlanner.Client.ReadingPlan;

namespace BiblePlanner.App;

/// <summary>Draws the back stack of the shared code over the main screen: opens what joins it and closes what leaves.</summary>
public sealed class RouteHost(DialogQueue dialogs, Action<IRoutePage?> showPage, Action<string> showNotice)
{
    private BridgeClient? _bridge;
    private AppTexts? _texts;
    private NavigationState? _state;
    private RouteStack _shown = RouteStack.Empty;
    private IRoutePage? _page;
    private Task<BridgeScreen>? _pageScreen;
    private RouteDialog? _dialog;
    private Task<BridgeScreen>? _dialogScreen;

    /// <summary>Starts over on another process, or on none, without telling the one that is gone.</summary>
    public void Connect(BridgeClient? bridge)
    {
        _bridge = bridge;
        _state = null;
        _shown = RouteStack.Empty;
        (_pageScreen, _dialogScreen) = (null, null);
        LeavePage();
        LeaveDialog();
    }

    public void ApplyTexts(AppTexts texts)
    {
        _texts = texts;
        _page?.ApplyTexts(texts);
        Draw();
    }

    public void Update(NavigationState state)
    {
        _state = state;
        Draw();
    }

    /// <summary>Whether there was a page over the main screen to go back from.</summary>
    public bool GoBack()
    {
        if (_page is null) return false;
        _ = _page.GoBackAsync();
        return true;
    }

    private void Draw()
    {
        if (_bridge is not { } bridge || _texts is not { } texts || _state is null) return;
        var next = RouteStack.From(_state);
        var previous = _shown;
        _shown = next;
        if (next.Dialog != previous.Dialog)
        {
            Close(ref _dialogScreen);
            LeaveDialog();
        }
        if (next.Page != previous.Page)
        {
            Close(ref _pageScreen);
            LeavePage();
            if (next.Page is { } page) OpenPage(bridge, page, texts);
        }
        if (next.Dialog != previous.Dialog && next.Dialog is { } dialog) OpenDialog(bridge, dialog, texts.Strings);
    }

    private void OpenPage(BridgeClient bridge, RouteState route, AppTexts texts)
    {
        Task<BridgeScreen>? screen = null;
        Task Send(object screenEvent) => SendAsync(screen, screenEvent);
        void Fail(string message) => OnOpenFailed(bridge, route, message);
        switch (route.Kind)
        {
            case RouteKind.BookDetails:
                var book = new BookPage(Send, dialogs, texts);
                screen = bridge.OpenAsync<BookDetailsState>("bookDetails", route.Id, book.Model.Update, _ => { }, Fail);
                _page = book;
                break;
            case RouteKind.Day:
                var day = new DayPage(Send, dialogs, showNotice, texts);
                screen = bridge.OpenAsync<DayScreenState>(
                    "day",
                    route.Id,
                    day.Model.Update,
                    action => day.Handle(action.Deserialize<DayAction>(BridgeJson.Options)!),
                    Fail);
                _page = day;
                break;
            default:
                throw new InvalidOperationException($"{route.Kind} has no page");
        }
        _pageScreen = screen;
        showPage(_page);
    }

    private void OpenDialog(BridgeClient bridge, RouteState route, AppStrings strings)
    {
        Task<BridgeScreen>? screen = null;
        Task Send(object screenEvent) => SendAsync(screen, screenEvent);
        void Fail(string message) => OnOpenFailed(bridge, route, message);
        void Show(RouteDialog dialog)
        {
            // A later state of the same screen has nothing new to ask.
            if (_dialog is not null) return;
            // One of an entry that left while its first state was on the way has nothing to ask anymore.
            if (_shown.Dialog != route) return;
            _dialog = dialog;
            dialogs.Show(dialog);
        }
        switch (route.Kind)
        {
            case RouteKind.EditPlanStartDate:
                var startDate = new StartDateDialog(strings, Send);
                screen = bridge.OpenAsync<StartDateState>("editPlanStartDate", route.Id, startDate.Update, _ => { }, Fail);
                Show(startDate);
                break;
            case RouteKind.DeleteAllProgress:
                var deleteProgress = new DeleteProgressDialog(strings, Send);
                screen = bridge.OpenAsync<DeleteProgressState>(
                    "deleteAllProgress",
                    route.Id,
                    deleteProgress.Update,
                    action =>
                    {
                        if (action.Deserialize<DialogAction>(BridgeJson.Options)?.Type == DialogAction.Error) deleteProgress.ShowError();
                    },
                    Fail);
                Show(deleteProgress);
                break;
            case RouteKind.DeleteNotes:
                screen = bridge.OpenAsync<EmptyState>("deleteNotes", route.Id, _ => Show(new QuestionDialog(
                    strings.Get("delete_notes_title"),
                    strings.Get("delete_notes_message"),
                    strings.Get("delete_notes_confirm"),
                    strings.Get("delete_notes_cancel"),
                    () => Send(DialogEvents.Confirm),
                    () => Send(DialogEvents.Cancel))), _ => { }, Fail);
                break;
            case RouteKind.AddNotesFreeWarning:
                // No "See Plans" until the paywall is here: it would only close the dialog.
                screen = bridge.OpenAsync<NotesLimitState>("addNotesFreeWarning", route.Id, limit => Show(new QuestionDialog(
                    strings.Get("add_notes_free_warning_title"),
                    strings.Get(
                        limit.Type == NotesLimitType.DAY
                            ? "add_notes_free_warning_day_message"
                            : "add_notes_free_warning_verse_message",
                        limit.MaxFreeNotesAmount),
                    confirm: null,
                    strings.Get("add_notes_free_warning_cancel"),
                    () => Send(DialogEvents.Confirm),
                    () => Send(DialogEvents.Cancel))), _ => { }, Fail);
                break;
        }
        _dialogScreen = screen;
    }

    // What can't open leaves the stack, or it would stay over a screen with nothing to close it.
    private void OnOpenFailed(BridgeClient bridge, RouteState route, string message)
    {
        AppLog.Write($"A screen didn't open: {message}");
        if (bridge == _bridge) CloseRequested?.Invoke(route.Id);
    }

    /// <summary>Asks for the entry with this id to be taken off the back stack, wherever it is by now.</summary>
    public event Action<int>? CloseRequested;

    private void LeavePage()
    {
        if (_page is null) return;
        _page.Leave();
        _page = null;
        showPage(null);
    }

    private void LeaveDialog()
    {
        _dialog?.Dismiss();
        _dialog = null;
    }

    /// <summary>Sends to a screen still opening once it has opened.</summary>
    internal static async Task SendAsync(Task<BridgeScreen>? screen, object screenEvent)
    {
        if (screen is not null) await (await screen).SendAsync(screenEvent);
    }

    private static void Close(ref Task<BridgeScreen>? screen)
    {
        if (screen is { } open) _ = CloseAsync(open);
        screen = null;
    }

    private static async Task CloseAsync(Task<BridgeScreen> screen) => await (await screen).DisposeAsync();
}
