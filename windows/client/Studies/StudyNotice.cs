using BiblePlanner.Client.App;
using BiblePlanner.Client.Localization;

namespace BiblePlanner.Client.Studies;

/// <summary>What a day's study says once.</summary>
/// <param name="Count">How many other studies are still being generated.</param>
public sealed record StudyNotice(string Type, int Count = 0)
{
    /// <summary>Null for one this version doesn't know.</summary>
    public AppNotice? ToNotice(AppStrings strings) => Type switch
    {
        "offline" => AppNotice.Error(strings.Get("day_study_card_offline")),
        "limitReached" => AppNotice.Information(strings.Get("day_study_limit_reached")),
        "wait" => AppNotice.Information(strings.GetPlural("day_study_wait_for_generations", Count)),
        _ => null,
    };
}
