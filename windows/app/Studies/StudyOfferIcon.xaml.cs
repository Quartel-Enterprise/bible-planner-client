using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Studies;

/// <summary>What stands for a study to generate: the AI's sparkle, or a lock when it needs Pro.</summary>
public sealed partial class StudyOfferIcon : UserControl
{
    public static readonly DependencyProperty IsLockedProperty =
        DependencyProperty.Register(nameof(IsLocked), typeof(bool), typeof(StudyOfferIcon), new PropertyMetadata(false));

    public StudyOfferIcon() => InitializeComponent();

    public bool IsLocked { get => (bool)GetValue(IsLockedProperty); set => SetValue(IsLockedProperty, value); }
}
