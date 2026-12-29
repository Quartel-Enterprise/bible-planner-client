using System.Globalization;
using System.Text;
using BiblePlanner.Client.App;

namespace BiblePlanner.Client.Help;

/// <summary>Where the app shows what the AI writes.</summary>
public enum AiContentSource
{
    Chat,
    DayStudy,
    ChapterStudy,
}

/// <summary>What a person does about a report, for the analytics.</summary>
public enum AiReportStep
{
    Clicked,
    EmailOpened,
    EmailCopied,
    Dismissed,
}

/// <summary>The message that tells support what the AI wrote wrong, for the person to finish and send.</summary>
/// <param name="Source">Where the text is.</param>
/// <param name="Address">Where it goes, for who has no email app.</param>
/// <param name="Url">The message to write.</param>
public sealed record AiReport(AiContentSource Source, string Address, string Url)
{
    /// <summary>The longest address every email app takes, which Windows cuts or refuses past 2,083.</summary>
    public const int LongestUrl = 2000;

    // Escaped, which leaves most of the address to the text. The passages of a long day would take it whole.
    private const int LongestPlace = 500;
    private const string Cut = "…";

    /// <param name="place">Its name for a person, such as a study and its passage.</param>
    /// <param name="text">What the AI wrote, whose end is left out when it is too long.</param>
    public static AiReport Of(AppTexts texts, AiContentSource source, string place, string text)
    {
        var strings = texts.Strings;
        var url = new StringBuilder($"mailto:{texts.SupportEmail}?subject=")
            .Append(Uri.EscapeDataString(strings.Get("windows_report_subject")))
            .Append("&body=")
            .Append(Uri.EscapeDataString($"{strings.Get("windows_report_question")}\r\n\r\n\r\n---\r\n"))
            .Append(Fit(place, LongestPlace))
            .Append(Uri.EscapeDataString("\r\n\r\n"));
        return new AiReport(source, texts.SupportEmail, url.Append(Fit(text, LongestUrl - url.Length)).ToString());
    }

    /// <summary>The parts of a study that has several, without the empty ones.</summary>
    internal static string Join(IEnumerable<string> parts) => string.Join("\n\n", parts.Where(part => part != ""));

    // Escaped, and cut by whole characters: half of an escaped one would make the address invalid.
    private static string Fit(string text, int length)
    {
        var whole = Uri.EscapeDataString(text);
        if (whole.Length <= length) return whole;
        var cut = Uri.EscapeDataString(Cut);
        var written = new StringBuilder();
        var characters = StringInfo.GetTextElementEnumerator(text);
        while (characters.MoveNext())
        {
            var character = Uri.EscapeDataString(characters.GetTextElement());
            if (written.Length + character.Length + cut.Length > length) break;
            written.Append(character);
        }
        return written.Append(cut).ToString();
    }
}
