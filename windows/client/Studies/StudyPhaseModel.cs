using BiblePlanner.Client.App;

namespace BiblePlanner.Client.Studies;

/// <summary>A step of a study being generated.</summary>
public sealed class StudyPhaseModel(int index) : Observable
{
    private string _text = "";
    private bool _isDone;
    private bool _isActive;

    public int Index { get; } = index;
    public string Text { get => _text; private set => Set(ref _text, value); }
    public bool IsDone { get => _isDone; private set => Set(ref _isDone, value); }
    public bool IsActive { get => _isActive; private set => Set(ref _isActive, value); }

    internal void Update(string text, int phase)
    {
        Text = text;
        IsDone = Index < phase;
        IsActive = Index == phase;
    }
}
