namespace BiblePlanner.Client.ReadingPlan;

/// <summary>What happens once on the Plans screen, named by its type.</summary>
public sealed record ReadingPlanAction(string Type)
{
    public const string NoProgressToDelete = "noProgressToDelete";
}
