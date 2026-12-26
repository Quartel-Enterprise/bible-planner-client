using System.Collections.ObjectModel;
using BiblePlanner.Client.Localization;

namespace BiblePlanner.Client.Versions;

public sealed class VersionGroupModel(string language) : Observable
{
    private string _title = "";

    public string Language { get; } = language;
    public ObservableCollection<VersionModel> Versions { get; } = [];
    public string Title { get => _title; private set => Set(ref _title, value); }

    internal static string NameOf(string language, AppStrings strings) => language switch
    {
        "en" => strings.Get("language_name_english"),
        "pt-BR" => strings.Get("language_name_portuguese_brazil"),
        "es" => strings.Get("language_name_spanish"),
        // One the shared code adds later.
        _ => language,
    };

    internal void Update(VersionGroupState group, AppStrings strings)
    {
        Title = NameOf(group.Language, strings);
        Versions.Match(
            [.. group.Versions.Select(version => version.Id)],
            version => version.Id,
            id => new VersionModel(id));
        for (var i = 0; i < group.Versions.Count; i++) Versions[i].Update(group.Versions[i], strings);
    }
}
