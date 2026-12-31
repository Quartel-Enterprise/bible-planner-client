namespace BiblePlanner.App.Covers;

/// <summary>A page with covers in it, which find it among what they are inside of.</summary>
public interface ICoverHost
{
    CoverStage Covers { get; }
}
