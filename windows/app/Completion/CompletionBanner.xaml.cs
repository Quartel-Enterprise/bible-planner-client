using BiblePlanner.Client.App;
using BiblePlanner.Client.Completion;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Completion;

/// <summary>Suggests, under the text being read, the study of the day that was just finished.</summary>
public sealed partial class CompletionBanner : UserControl
{
    public CompletionBanner(Func<object, Task> send, AppTexts texts)
    {
        Model = new CompletionModel(send);
        InitializeComponent();
        ApplyTexts(texts);
    }

    public CompletionModel Model { get; }

    public void ApplyTexts(AppTexts texts)
    {
        var close = texts.Strings.Get("sheet_close");
        AutomationProperties.SetName(CloseButton, close);
        ToolTipService.SetToolTip(CloseButton, close);
        Model.UpdateTexts(texts);
    }

    private async void OnStudyClick(object sender, RoutedEventArgs e) => await Model.OpenStudyAsync();

    private async void OnCloseClick(object sender, RoutedEventArgs e) => await Model.CloseAsync();
}
