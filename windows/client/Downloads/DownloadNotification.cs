using System.Xml.Linq;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Episodes;

namespace BiblePlanner.Client.Downloads;

/// <summary>A notification that tells how a download ended.</summary>
/// <param name="Tag">Its name, one for each download, so the next one takes its place.</param>
/// <param name="Content">What it says and opens, as Windows reads it.</param>
public sealed record DownloadNotification(string Tag, bool IsEpisode, string Content)
{
    /// <summary>Null for an action that ends no download.</summary>
    public static DownloadNotification? From(DownloadsAction action, AppTexts texts) => action switch
    {
        { Type: DownloadsAction.VersionEnded, Id: { } id, Name: { } name } => new DownloadNotification(
            id,
            IsEpisode: false,
            ContentOf(
                texts.Strings.Get(action.IsSuccess ? "notification_complete_title" : "notification_error_title", name),
                texts.Strings.Get(action.IsSuccess ? "notification_complete_message" : "notification_error_message"),
                new DownloadLink(null, action.IsSuccess))),
        { Type: DownloadsAction.EpisodeEnded, Id: { } id, BookId: { } book } => new DownloadNotification(
            id,
            IsEpisode: true,
            ContentOf(
                texts.Strings.Get(action.IsSuccess ? "windows_episode_download_complete" : "episodes_download_failed"),
                EpisodeTexts.PlaceOf(texts.BookName(book), action.Episode, texts.Strings),
                new DownloadLink(book, action.IsSuccess))),
        _ => null,
    };

    private static string ContentOf(string title, string text, DownloadLink link) => new XElement(
        "toast",
        new XAttribute("activationType", "protocol"),
        new XAttribute("launch", link.ToUri().AbsoluteUri),
        new XElement(
            "visual",
            new XElement(
                "binding",
                new XAttribute("template", "ToastGeneric"),
                new XElement("text", title),
                new XElement("text", text)))).ToString(SaveOptions.DisableFormatting);
}
