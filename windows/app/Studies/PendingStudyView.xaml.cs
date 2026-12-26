using BiblePlanner.Client.Localization;
using BiblePlanner.Client.Studies;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Studies;

/// <summary>A study that isn't there to read yet, on its own page.</summary>
public sealed partial class PendingStudyView : UserControl
{
    private readonly Func<Task> _generate;
    private readonly Func<Task> _retry;

    public PendingStudyView(PendingStudyModel model, Func<Task> generate, Func<Task> retry)
    {
        (Model, _generate, _retry) = (model, generate, retry);
        InitializeComponent();
    }

    public PendingStudyModel Model { get; }

    public static string OfferGlyph(bool isLocked) => isLocked ? "\uE72E" : "\uE945";

    /// <summary>A step still to come is dimmed.</summary>
    public static double PhaseOpacity(bool isDone, bool isActive) => isDone || isActive ? 1 : 0.6;

    public void ApplyTexts(AppStrings strings)
    {
        ErrorTitle.Text = strings.Get("study_error_title");
        RetryButton.Content = strings.Get("study_retry");
    }

    private async void OnOfferClick(object sender, RoutedEventArgs e) => await _generate();

    private async void OnRetryClick(object sender, RoutedEventArgs e) => await _retry();
}
