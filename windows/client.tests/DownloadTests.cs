using System.Xml.Linq;
using BiblePlanner.Client.Downloads;
using BiblePlanner.Client.ReadingPlan;
using BiblePlanner.Client.Reminders;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class DownloadTests
{
    [Theory]
    [InlineData("en", true, "NVI ready!", "Bible downloaded successfully.")]
    [InlineData("pt-BR", false, "Erro no download — NVI", "Ocorreu um erro. Abra o app para tentar novamente.")]
    public void Says_how_the_download_of_a_version_ended(string locale, bool isSuccess, string title, string text)
    {
        var action = new DownloadsAction(DownloadsAction.VersionEnded, "version-nvi", Name: "NVI", IsSuccess: isSuccess);

        var notification = DownloadNotification.From(action, Recorder.Texts(locale))!;

        Assert.Equal(("version-nvi", false), (notification.Tag, notification.IsEpisode));
        AssertSays(notification, title, text, new DownloadLink(null, isSuccess));
    }

    [Theory]
    [InlineData(3, true, "Episode downloaded")]
    [InlineData(0, false, "Couldn't download the episode. Try again.")]
    public void Says_how_the_download_of_an_episode_ended(int episode, bool isSuccess, string title)
    {
        var action = new DownloadsAction(
            DownloadsAction.EpisodeEnded, "episode-GEN", BookId: "GEN", Episode: episode, IsSuccess: isSuccess);

        var notification = DownloadNotification.From(action, Recorder.Texts())!;

        Assert.True(notification.IsEpisode);
        var text = XElement.Parse(notification.Content).Descendants("text").Last().Value;
        Assert.Contains("Genesis", text, StringComparison.Ordinal);
        AssertSays(notification, title, text, new DownloadLink("GEN", isSuccess));
    }

    [Fact]
    public void Says_nothing_of_a_download_that_did_not_end() =>
        Assert.Null(DownloadNotification.From(new DownloadsAction(DownloadsAction.Dismiss, "version-nvi"), Recorder.Texts()));

    [Theory]
    [InlineData("bibleplanner://download/versions/done")]
    [InlineData("bibleplanner-windows://download/versions")]
    [InlineData("bibleplanner-windows://download/versions/other")]
    [InlineData("bibleplanner-windows://download/series/done")]
    [InlineData("bibleplanner-windows://download/series/GENESIS/done")]
    [InlineData("bibleplanner-windows://download/series/%22%22%22/done")]
    public void Opens_nothing_from_another_address(string address) => Assert.Null(NotificationLink.From(new Uri(address), "key"));

    [Fact]
    public void Tells_a_reminder_from_a_download()
    {
        var day = new ReminderLink(ReadingPlanType.BOOKS, 1, 3);
        var download = new DownloadLink("GEN", IsSuccess: true);

        Assert.Equal(day, NotificationLink.From(day.ToUri("key"), "key"));
        Assert.Equal(download, NotificationLink.From(download.ToUri(), "key"));
        Assert.False(download.IsWindowless);
    }

    private static void AssertSays(DownloadNotification notification, string title, string text, DownloadLink link)
    {
        var toast = XElement.Parse(notification.Content);
        Assert.Equal([title, text], toast.Descendants("text").Select(line => line.Value));
        Assert.Equal(link, DownloadLink.From(new Uri(toast.Attribute("launch")!.Value)));
    }
}
