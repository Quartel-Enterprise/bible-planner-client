using BiblePlanner.Client.Covers;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class CoverTests
{
    [Fact]
    public void Gives_the_segments_as_a_part_of_each_file()
    {
        Assert.Equal((0, 0.4), Ends(CoverSegment.Loop(CoverKind.BOOK)));
        Assert.Equal((0, 0.4), Ends(CoverSegment.Loop(CoverKind.BOOK_HEADER)));
        Assert.Equal((0, 1), Ends(CoverSegment.Loop(CoverKind.SERIES)));
        Assert.Equal((0.4, 0.6), Ends(CoverSegment.Finale));
        Assert.Equal((0.6, 1), Ends(CoverSegment.Finished));
        Assert.Equal((8, 4), (CoverSegment.Finished.Length.TotalSeconds, CoverSegment.Finale.Length.TotalSeconds));
    }

    [Fact]
    public void Tells_where_a_repeated_segment_is()
    {
        Assert.Equal(0.1, CoverSegment.Loop(CoverKind.BOOK).At(TimeSpan.FromSeconds(10)), precision: 6);
        Assert.Equal(0.8, CoverSegment.Finished.At(TimeSpan.FromSeconds(4)), precision: 6);
    }

    [Fact]
    public void Keeps_a_book_nobody_started_grey_and_still()
    {
        var picture = Picture(readShare: 0);

        Assert.Equal((false, true, false), (picture.IsMoving, picture.NeedsGrey, picture.NeedsColors));
    }

    [Fact]
    public void Colors_the_part_read_over_the_grey_drawing()
    {
        var picture = Picture(readShare: 0.5);

        Assert.Equal((true, true, true, 0.5), (picture.IsMoving, picture.NeedsGrey, picture.NeedsColors, picture.ColoredShare));
        Assert.Equal(CoverSegment.Loop(CoverKind.BOOK), picture.Segment);
    }

    [Fact]
    public void Gives_nothing_of_the_finale_away_until_it_is_seen()
    {
        Assert.Equal(CoverSegment.Loop(CoverKind.BOOK), Picture(readShare: 1).Segment);
        Assert.Equal(CoverSegment.Finished, Picture(readShare: 1, isFinaleVisible: true).Segment);
        Assert.False(Picture(readShare: 1).NeedsGrey);
    }

    [Fact]
    public void Stops_at_the_same_picture_where_nothing_may_move()
    {
        var picture = Picture(readShare: 1, isFinaleVisible: true, canMove: false);

        Assert.False(picture.IsMoving);
        Assert.Equal(0.6, picture.Segment.From);
    }

    [Fact]
    public void Shows_a_series_in_full_color_and_without_a_finale()
    {
        var picture = CoverPicture.Of(CoverKind.SERIES, readShare: 0, isFinaleVisible: true, canMove: true);

        Assert.Equal((true, false, 1), (picture.IsMoving, picture.NeedsGrey, picture.ColoredShare));
        Assert.Equal(CoverSegment.Loop(CoverKind.SERIES), picture.Segment);
    }

    [Fact]
    public void Takes_as_long_to_color_as_what_was_read()
    {
        Assert.Equal(TimeSpan.FromSeconds(2), CoverPicture.RiseBetween(0, 1));
        Assert.Equal(TimeSpan.FromSeconds(0.5), CoverPicture.RiseBetween(0.75, 0.5));
    }

    [Fact]
    public void Runs_to_the_finale_in_two_seconds_at_most_and_never_slower_than_it_plays()
    {
        Assert.Equal(4, CoverPicture.RateToFinale(TimeSpan.FromSeconds(8)));
        Assert.Equal(1, CoverPicture.RateToFinale(TimeSpan.FromSeconds(1)));
    }

    private static CoverPicture Picture(double readShare, bool isFinaleVisible = false, bool canMove = true) =>
        CoverPicture.Of(CoverKind.BOOK, readShare, isFinaleVisible, canMove);

    private static (double From, double To) Ends(CoverSegment segment) => (segment.From, segment.To);
}
