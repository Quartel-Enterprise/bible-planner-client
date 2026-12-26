using BiblePlanner.Client.Navigation;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class RouteStackTests
{
    private static readonly RouteState Main = new(1, RouteKind.Main);
    private static readonly RouteState Day = new(2, RouteKind.Day);
    private static readonly RouteState Notes = new(3, RouteKind.DeleteNotes);

    [Fact]
    public void Shows_nothing_over_the_main_screen_alone() =>
        Assert.Equal(new RouteStack(null, null), RouteStack.From(new([Main])));

    [Fact]
    public void Keeps_the_page_under_a_dialog() =>
        Assert.Equal(new RouteStack(Day, Notes), RouteStack.From(new([Main, Day, Notes])));

    [Fact]
    public void Shows_a_dialog_over_the_main_screen()
    {
        var startDate = new RouteState(4, RouteKind.EditPlanStartDate);

        Assert.Equal(new RouteStack(null, startDate), RouteStack.From(new([Main, startDate])));
    }

    [Fact]
    public void Shows_a_book_as_a_page()
    {
        var book = new RouteState(4, RouteKind.BookDetails);

        Assert.Equal(new RouteStack(book, null), RouteStack.From(new([Main, book])));
    }

    [Fact]
    public void Leaves_out_a_dialog_a_page_covers() =>
        Assert.Equal(new RouteStack(Day, null), RouteStack.From(new([Main, Notes, Day])));
}
