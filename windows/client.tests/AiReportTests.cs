using BiblePlanner.Client.Help;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class AiReportTests
{
    [Theory]
    [InlineData("en", "AI content report", "What is wrong, and in which part?")]
    [InlineData("pt-BR", "Denúncia de conteúdo da IA", "O que há de errado, e em qual parte?")]
    [InlineData("es", "Denuncia de contenido de la IA", "¿Qué tiene de malo y en qué parte?")]
    public void Writes_to_support_with_the_place_and_the_text(string locale, string subject, string question)
    {
        var report = AiReport.Of(Recorder.Texts(locale), AiContentSource.DayStudy, "Daily study: Genesis 1-3", "Light & \"dark\" = 100%?\nYes");

        Assert.Equal((AiContentSource.DayStudy, "support@example.com"), (report.Source, report.Address));
        Assert.StartsWith("mailto:support@example.com?subject=", report.Url, StringComparison.Ordinal);
        Assert.Equal(subject, Part(report, "subject"));
        Assert.Equal(
            $"{question}\r\n\r\n\r\n---\r\nDaily study: Genesis 1-3\r\n\r\nLight & \"dark\" = 100%?\nYes",
            Part(report, "body"));
    }

    [Theory]
    [InlineData("a")]
    [InlineData("ção ")]
    [InlineData("🙏🏽")]
    public void Leaves_out_the_end_of_a_text_too_long_for_an_address(string piece)
    {
        var report = AiReport.Of(Recorder.Texts(), AiContentSource.Chat, "Assistant", string.Concat(Enumerable.Repeat(piece, 3000)));

        // Nearly all the room is used, and no character is cut in half.
        Assert.InRange(report.Url.Length, AiReport.LongestUrl - 100, AiReport.LongestUrl);
        var written = Part(report, "body").Split("Assistant\r\n\r\n")[1];
        Assert.EndsWith("…", written, StringComparison.Ordinal);
        Assert.StartsWith(written[..^1], string.Concat(Enumerable.Repeat(piece, 3000)), StringComparison.Ordinal);
        Assert.DoesNotContain('\uFFFD', written);
    }

    [Fact]
    public void Leaves_room_for_the_text_after_a_place_too_long()
    {
        var report = AiReport.Of(
            Recorder.Texts("pt-BR"),
            AiContentSource.DayStudy,
            string.Concat(Enumerable.Repeat("Gênesis 1-3, ", 300)),
            string.Concat(Enumerable.Repeat("luz ", 1000)));

        Assert.InRange(report.Url.Length, AiReport.LongestUrl - 100, AiReport.LongestUrl);
        Assert.Contains("…\r\n\r\nluz luz", Part(report, "body"), StringComparison.Ordinal);
    }

    private static string Part(AiReport report, string name) => Uri.UnescapeDataString(
        report.Url.Split('?', 2)[1].Split('&').Single(part => part.StartsWith($"{name}=", StringComparison.Ordinal))[(name.Length + 1)..]);
}
