using BiblePlanner.Client.Covers;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class CoverHeaderTests
{
    private const double Range = 200;

    [Fact]
    public void Is_three_quarters_as_tall_as_a_narrow_page_is_wide()
    {
        Assert.Equal(324, CoverHeader.FullHeight(432));
    }

    [Theory]
    [InlineData(600, 264)]
    [InlineData(872, 400)]
    [InlineData(900, 400)]
    public void Leaves_a_card_beside_it_as_much_room_until_it_is_400_wide(double page, double card)
    {
        Assert.Equal(card, CoverHeader.CardWidth(page));
        Assert.Equal(16.0 / 9, card / CoverHeader.CardHeight(card), precision: 6);
    }

    [Theory]
    [InlineData(false, 0.70, false)]
    [InlineData(false, 0.75, true)]
    [InlineData(true, 0.70, true)]
    [InlineData(true, 0.65, false)]
    public void Folds_later_than_it_unfolds(bool wasFolded, double part, bool isFolded)
    {
        Assert.Equal(isFolded, CoverHeader.IsFolded(wasFolded, part * Range, Range));
    }

    [Fact]
    public void Never_folds_where_the_bar_is_as_tall_as_the_cover()
    {
        Assert.False(CoverHeader.IsFolded(wasFolded: false, offset: 10, range: 0));
    }
}
