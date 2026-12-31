using System.ComponentModel;

namespace BiblePlanner.Client;

/// <summary>A model that says whether what draws it is shown.</summary>
public interface IHideable : INotifyPropertyChanged
{
    bool IsShown { get; }
}
