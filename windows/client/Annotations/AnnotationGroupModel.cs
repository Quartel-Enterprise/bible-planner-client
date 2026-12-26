using System.Collections.ObjectModel;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Localization;

namespace BiblePlanner.Client.Annotations;

/// <summary>The passages marked today, yesterday or in a month.</summary>
public sealed class AnnotationGroupModel : Observable
{
    private string _title = "";

    internal AnnotationGroupModel((AnnotationGroupKind, int?, int?) key) => Key = key;

    public ObservableCollection<AnnotationModel> Items { get; } = [];
    public string Title { get => _title; private set => Set(ref _title, value); }

    internal (AnnotationGroupKind, int?, int?) Key { get; }

    internal static (AnnotationGroupKind, int?, int?) KeyOf(AnnotationGroupState group) => (group.Kind, group.Month, group.Year);

    internal void Update(AnnotationGroupState group, AppTexts texts)
    {
        Title = TitleOf(group, texts.Strings);
        Items.Match([.. group.Items.Select(item => item.Key)], item => item.Key, key => new AnnotationModel(key));
        for (var i = 0; i < group.Items.Count; i++) Items[i].Update(group.Items[i], texts);
    }

    private static string TitleOf(AnnotationGroupState group, AppStrings strings)
    {
        if (group.Kind == AnnotationGroupKind.Yesterday) return strings.Get("date_yesterday");
        if (group.Month is not { } month) return strings.Get("date_today");
        var name = group.Year is { } year
            ? new DateTime(year, month, 1).ToString("Y", strings.Culture)
            : strings.Culture.DateTimeFormat.GetMonthName(month);
        // Portuguese and Spanish write months in lowercase, which a title doesn't.
        return strings.Culture.TextInfo.ToUpper(name[..1]) + name[1..];
    }
}
