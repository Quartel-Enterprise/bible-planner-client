using BiblePlanner.Client.Navigation;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class RouteStackTests
{
    private static readonly RouteState Main = new(1, RouteKind.Main);
    private static readonly RouteState Day = new(2, RouteKind.Day);
    private static readonly RouteState Reader = new(3, RouteKind.Reader);
    private static readonly RouteState Notes = new(4, RouteKind.DeleteNotes);

    [Fact]
    public void Shows_nothing_over_the_main_screen_alone() => AssertStack([Main], pages: [], dialog: null);

    [Fact]
    public void Keeps_the_pages_another_one_covers() =>
        AssertStack([Main, Day, Reader], pages: [Day, Reader], dialog: null);

    [Fact]
    public void Keeps_the_page_under_a_dialog() => AssertStack([Main, Day, Notes], pages: [Day], dialog: Notes);

    [Fact]
    public void Shows_a_dialog_over_the_main_screen() => AssertStack([Main, Notes], pages: [], dialog: Notes);

    [Fact]
    public void Leaves_out_a_dialog_a_page_covers() => AssertStack([Main, Notes, Day], pages: [Day], dialog: null);

    [Fact]
    public void Keeps_the_selection_beside_the_reader_while_something_covers_it()
    {
        var selection = new RouteState(5, RouteKind.VerseSelection);
        var note = new RouteState(6, RouteKind.VerseNote);

        var alone = RouteStack.From(new NavigationState([Main, Reader, selection]));
        var covered = RouteStack.From(new NavigationState([Main, Reader, selection, note]));

        Assert.Equal((selection, (RouteState?)null), (alone.Panel, alone.Dialog));
        Assert.Equal((selection, note), (covered.Panel, covered.Dialog));
        Assert.Equal([Reader], covered.Pages);
    }

    [Theory]
    [InlineData(RouteKind.Day, false)]
    [InlineData(RouteKind.BookDetails, false)]
    [InlineData(RouteKind.Reader, false)]
    [InlineData(RouteKind.BibleVersions, false)]
    [InlineData(RouteKind.Annotations, false)]
    [InlineData(RouteKind.ShareVerseImage, false)]
    [InlineData(RouteKind.ReaderAppearance, true)]
    [InlineData(RouteKind.DeleteVersion, true)]
    [InlineData(RouteKind.PendingBibleUpdates, true)]
    [InlineData(RouteKind.VerseNote, true)]
    [InlineData(RouteKind.ShareVerse, true)]
    [InlineData(RouteKind.EditPlanStartDate, true)]
    [InlineData(RouteKind.DeleteAllProgress, true)]
    [InlineData(RouteKind.AddNotesFreeWarning, true)]
    [InlineData(RouteKind.Theme, true)]
    [InlineData(RouteKind.Language, true)]
    [InlineData(RouteKind.Login, true)]
    [InlineData(RouteKind.LoginWarning, true)]
    [InlineData(RouteKind.LoginNudge, true)]
    [InlineData(RouteKind.Logout, true)]
    [InlineData(RouteKind.AccountDetails, false)]
    [InlineData(RouteKind.CropPhoto, false)]
    [InlineData(RouteKind.DayStudy, false)]
    [InlineData(RouteKind.ChapterStudy, false)]
    [InlineData(RouteKind.Chat, false)]
    [InlineData(RouteKind.Player, false)]
    [InlineData(RouteKind.ReleaseNotes, false)]
    [InlineData(RouteKind.Legal, false)]
    [InlineData(RouteKind.Support, true)]
    [InlineData(RouteKind.Watch, true)]
    [InlineData(RouteKind.MobileApp, true)]
    [InlineData(RouteKind.ReadingReminder, true)]
    [InlineData(RouteKind.ProLimit, true)]
    [InlineData(RouteKind.Paywall, false)]
    [InlineData(RouteKind.Congrats, true)]
    [InlineData(RouteKind.Subscription, false)]
    [InlineData(RouteKind.Donation, true)]
    [InlineData(RouteKind.PixQr, true)]
    [InlineData(RouteKind.DeleteColor, true)]
    [InlineData(RouteKind.Completion, true)]
    [InlineData(RouteKind.StudySuggestion, true)]
    [InlineData(RouteKind.RenameDevice, true)]
    [InlineData(RouteKind.DeleteAccount, true)]
    [InlineData(RouteKind.EditProfile, true)]
    [InlineData(RouteKind.EditName, true)]
    [InlineData(RouteKind.PhotoSource, true)]
    [InlineData(RouteKind.ExpandedPhoto, true)]
    [InlineData(RouteKind.InAppUpdate, true)]
    [InlineData(RouteKind.BookFinale, true)]
    public void Tells_the_pages_from_the_dialogs(RouteKind kind, bool isDialog)
    {
        var route = new RouteState(9, kind);

        AssertStack([Main, route], pages: isDialog ? [] : [route], dialog: isDialog ? route : null);
    }

    private static void AssertStack(RouteState[] routes, RouteState[] pages, RouteState? dialog)
    {
        var stack = RouteStack.From(new NavigationState(routes));

        Assert.Equal(pages, stack.Pages);
        Assert.Equal(dialog, stack.Dialog);
    }
}
