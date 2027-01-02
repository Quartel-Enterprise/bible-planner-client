using BiblePlanner.Client.Reminders;

namespace BiblePlanner.Client.Downloads;

/// <summary>Where the notification of a download that ended leads.</summary>
/// <param name="BookId">The book of the episode's series, null for a Bible version, which goes to their list.</param>
public sealed record DownloadLink(string? BookId, bool IsSuccess) : NotificationLink
{
    private const string Host = "download";
    private const string Versions = "versions";
    private const string Series = "series";
    private const string Done = "done";
    private const string Failed = "failed";

    public Uri ToUri()
    {
        var end = IsSuccess ? Done : Failed;
        return new Uri($"{Scheme}://{Host}/" + (BookId is null ? $"{Versions}/{end}" : $"{Series}/{BookId}/{end}"));
    }

    /// <summary>Null for any other address, since a page can open one too: it may only show one of these pages.</summary>
    public static DownloadLink? From(Uri? address)
    {
        if (address is not { IsAbsoluteUri: true, Scheme: Scheme, Host: Host }) return null;
        return address.AbsolutePath.Split('/', StringSplitOptions.RemoveEmptyEntries) switch
        {
            [Versions, Done or Failed] parts => new DownloadLink(null, parts[1] == Done),
            // The shared code names a book by three letters or digits.
            [Series, { Length: 3 } book, Done or Failed] parts when book.All(char.IsAsciiLetterOrDigit) => new DownloadLink(book, parts[2] == Done),
            _ => null,
        };
    }
}
