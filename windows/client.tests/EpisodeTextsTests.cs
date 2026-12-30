using BiblePlanner.Client.Episodes;
using BiblePlanner.Client.Localization;
using Xunit;

namespace BiblePlanner.Client.Tests;

/// <summary>A series counts from its introduction, episode 0, which is called by its name.</summary>
public sealed class EpisodeTextsTests
{
    private readonly AppStrings _strings = new("en");

    [Theory]
    [InlineData(0, "Introduction", "Genesis · Introduction")]
    [InlineData(1, "Ep. 1", "Genesis · Ep. 1")]
    public void Says_where_an_episode_is_in_its_series(int number, string shortNumber, string place)
    {
        Assert.Equal(shortNumber, EpisodeTexts.NumberOf(number, _strings));
        Assert.Equal(place, EpisodeTexts.PlaceOf("Genesis", number, _strings));
    }

    [Theory]
    [InlineData(0, 16, "Introduction")]
    [InlineData(0, null, "Introduction")]
    [InlineData(3, 16, "Episode 3 of 16")]
    [InlineData(3, null, "Episode 3")]
    public void Counts_only_the_episodes_that_have_a_number(int number, int? count, string text) =>
        Assert.Equal(text, EpisodeTexts.NumberInFullOf(number, count, _strings));

    [Theory]
    [InlineData(ContinueEpisodeKind.CONTINUE, "Continue · Introduction")]
    [InlineData(ContinueEpisodeKind.START, "Start · Introduction")]
    [InlineData(ContinueEpisodeKind.LISTEN_AGAIN, "Listen again")]
    public void Offers_the_introduction_by_its_name(ContinueEpisodeKind kind, string text) =>
        Assert.Equal(text, EpisodeTexts.ContinueOf(kind, 0, _strings));

    [Theory]
    [InlineData(0, "Remove Genesis, introduction", "The introduction will need a connection to play again.")]
    [InlineData(2, "Remove Genesis, episode 2", "Episode 2 will need a connection to play again.")]
    public void Says_what_removing_a_download_does(int number, string button, string message)
    {
        Assert.Equal(button, EpisodeTexts.RemovalOf("Genesis", number, _strings));
        Assert.Equal(message, EpisodeTexts.RemovalMessageOf(number, _strings));
    }
}
