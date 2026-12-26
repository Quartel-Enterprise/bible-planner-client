using System.Collections.ObjectModel;
using BiblePlanner.Client.App;

namespace BiblePlanner.Client.Versions;

public sealed class VersionGroupModel(string language) : Observable
{
    private string _title = "";

    public string Language { get; } = language;
    public ObservableCollection<VersionModel> Versions { get; } = [];
    public string Title { get => _title; private set => Set(ref _title, value); }

    internal void Update(VersionGroupState group, AppTexts texts)
    {
        var strings = texts.Strings;
        Title = texts.LanguageName(group.Language);
        Versions.Match(
            [.. group.Versions.Select(version => version.Id)],
            version => version.Id,
            id => new VersionModel(id));
        for (var i = 0; i < group.Versions.Count; i++) Versions[i].Update(group.Versions[i], strings);
    }
}
