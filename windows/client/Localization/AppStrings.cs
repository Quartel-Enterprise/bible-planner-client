using System.Globalization;
using System.Reflection;
using System.Text.RegularExpressions;
using System.Xml.Linq;

namespace BiblePlanner.Client.Localization;

/// <summary>The app's texts in one language, read from the Android string files linked into this assembly.</summary>
public sealed partial class AppStrings
{
    private const string DefaultFolder = "values";
    private readonly Dictionary<string, string> _texts = [];
    private readonly Dictionary<string, Dictionary<string, string>> _plurals = [];

    /// <param name="locale">"en", "pt-BR" or "es", as the shared code names the app's language.</param>
    public AppStrings(string locale)
    {
        Culture = CultureInfo.GetCultureInfo(locale);
        var folder = locale switch
        {
            "pt-BR" => "values-pt-rBR",
            "es" => "values-es",
            _ => DefaultFolder,
        };
        // English first, so a text left untranslated on purpose is still there.
        Load(DefaultFolder);
        if (folder != DefaultFolder) Load(folder);
    }

    public CultureInfo Culture { get; }

    public string Get(string name, params object[] arguments) =>
        _texts.TryGetValue(name, out var text)
            ? Format(text, arguments)
            : throw new KeyNotFoundException($"There is no text {name}");

    /// <summary>The same text in pieces, for one whose arguments are drawn apart from its words, as links are.</summary>
    public IReadOnlyList<TextPiece> GetPieces(string name, params object[] arguments)
    {
        var text = Get(name);
        var pieces = new List<TextPiece>();
        var (end, next) = (0, 0);
        foreach (Match match in Placeholder().Matches(text))
        {
            if (match.Index > end) pieces.Add(new TextPiece(text[end..match.Index], null));
            pieces.Add(Fill(match, arguments, ref next));
            end = match.Index + match.Length;
        }
        if (end < text.Length) pieces.Add(new TextPiece(text[end..], null));
        return pieces;
    }

    public string? GetOrNull(string name) => _texts.GetValueOrDefault(name);

    /// <summary>The count is also the text's first argument, as in almost every plural of the app.</summary>
    public string GetPlural(string name, int count, params object[] others) => GetPluralOf(name, count, [count, .. others]);

    /// <summary>For a text whose first argument isn't the count, which goes with the others when it says it.</summary>
    public string GetPluralOf(string name, int count, params object[] arguments)
    {
        var forms = _plurals[name];
        // The three languages have the same two forms, and Portuguese takes "one" for zero too.
        var isOne = count == 1 || (count == 0 && Culture.TwoLetterISOLanguageName == "pt");
        // Android takes a plural with "other" alone, which a translation may leave it at.
        return Format(isOne && forms.TryGetValue("one", out var one) ? one : forms["other"], arguments);
    }

    private string Format(string text, object[] arguments)
    {
        if (arguments.Length == 0) return text;
        var next = 0;
        return Placeholder().Replace(text, match => Fill(match, arguments, ref next).Text);
    }

    /// <param name="next">For a place without a number, which takes the argument after the one the last such took.</param>
    private TextPiece Fill(Match place, object[] arguments, ref int next)
    {
        if (place.Value == "%%") return new TextPiece("%", null);
        var number = place.Groups[1];
        var index = number.Success ? int.Parse(number.Value, CultureInfo.InvariantCulture) - 1 : next++;
        return new TextPiece(Convert.ToString(arguments[index], Culture) ?? "", index);
    }

    private void Load(string folder)
    {
        var assembly = Assembly.GetExecutingAssembly();
        var names = assembly.GetManifestResourceNames()
            .Where(name => name.EndsWith("/" + folder, StringComparison.Ordinal));
        foreach (var name in names)
        {
            using var stream = assembly.GetManifestResourceStream(name)!;
            var resources = XDocument.Load(stream).Root!;
            foreach (var text in resources.Elements("string")) _texts[NameOf(text)] = Unescape(text.Value);
            foreach (var plural in resources.Elements("plurals"))
            {
                _plurals[NameOf(plural)] = plural.Elements("item").ToDictionary(
                    item => item.Attribute("quantity")!.Value,
                    item => Unescape(item.Value));
            }
        }
    }

    private static string NameOf(XElement element) => element.Attribute("name")!.Value;

    private static string Unescape(string text)
    {
        // Android drops the quotes around a text, which only keep its spaces.
        if (text.Length > 1 && text[0] == '"' && text[^1] == '"') text = text[1..^1];
        return Escape().Replace(text, match => match.Value[1] switch
        {
            'n' => "\n",
            'u' => ((char)Convert.ToInt32(match.Value[2..], 16)).ToString(),
            var letter => letter.ToString(),
        });
    }

    [GeneratedRegex(@"\\(u[0-9a-fA-F]{4}|[n'""\\])")]
    private static partial Regex Escape();

    [GeneratedRegex(@"%(?:(\d+)\$)?[ds]|%%")]
    private static partial Regex Placeholder();
}
