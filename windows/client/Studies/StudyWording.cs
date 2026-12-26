namespace BiblePlanner.Client.Studies;

/// <summary>The names of the texts a place says about its study, which only differ in how they start.</summary>
public sealed record StudyWording(string Prefix, string Title, string GeneratingTitle, IReadOnlyList<string> Phases)
{
    private static readonly string[] DayPhases = ["phase_reading", "phase_chapters", "phase_context", "phase_questions"];

    public static readonly StudyWording DayCard = new("day_study_card", "title", "day_study_card_generating_title", DayPhases);

    public static readonly StudyWording Day = new("day_study", "title", "study_generating_title", DayPhases);

    public static readonly StudyWording Chapter = new(
        "chapter_study",
        "hero_title",
        "study_generating_title",
        ["phase_reading", "phase_summary", "phase_context", "phase_questions"]);

    public string Name(string text) => $"{Prefix}_{text}";

    /// <summary>The text of a step, from 0; past the last one it stays there, since the study is about to show.</summary>
    public string PhaseName(int phase) => Name(Phases[Math.Clamp(phase, 0, Phases.Count - 1)]);
}
