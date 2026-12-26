using BiblePlanner.App.Dialogs;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Completion;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Completion;

/// <summary>Says a day of the plan was read, and suggests its study.</summary>
public sealed partial class CompletionDialog : RouteDialog
{
    private readonly CompletionModel _model;
    private readonly TextBlock _kicker = Text("KickerStyle");
    private readonly TextBlock _body = Text("BodyTextBlockStyle");
    private readonly TextBlock _studyTitle = Text("BodyStrongTextBlockStyle");
    private readonly TextBlock _studySubtitle = Text("SecondaryTextStyle");
    private readonly TextBlock _hint = Text("SecondaryTextStyle");

    public CompletionDialog(AppTexts texts, Func<object, Task> send)
    {
        _model = new CompletionModel(send);
        _model.UpdateTexts(texts);
        CloseButtonText = texts.Strings.Get("sheet_close");
        // Until a study is offered, which may never be: Update only sets it again when the button's text changes.
        DefaultButton = ContentDialogButton.Close;
        // A third button in the row would have no room for its text.
        var neverShow = new HyperlinkButton
        {
            Content = texts.Strings.Get("day_reading_complete_never_show"),
            Padding = new Thickness(0, 4, 0, 4),
        };
        neverShow.Click += async (_, _) => await AnswerAsync(_model.NeverShowAgainAsync);
        Content = new StackPanel
        {
            Spacing = 12,
            Children =
            {
                _kicker,
                _body,
                new Border
                {
                    Style = (Style)Application.Current.Resources["CardStyle"],
                    Child = new StackPanel { Spacing = 2, Children = { _studyTitle, _studySubtitle } },
                },
                _hint,
                neverShow,
            },
        };
    }

    public void Update(CompletionState state)
    {
        _model.Update(state);
        Title = _model.Title;
        _kicker.Text = _model.Kicker;
        _body.Text = _model.Body;
        _studyTitle.Text = _model.StudyTitle;
        _studySubtitle.Text = _model.StudySubtitle;
        _hint.Text = _model.Hint;
        _hint.Visibility = Visible.WithText(_model.Hint);
        // It has none until what it offers is known.
        if (PrimaryButtonText == _model.Button) return;
        PrimaryButtonText = _model.Button;
        // Set again, since the dialog doesn't highlight one that shows up later.
        DefaultButton = ContentDialogButton.None;
        DefaultButton = _model.Button == "" ? ContentDialogButton.Close : ContentDialogButton.Primary;
    }

    /// <summary>Without a connection the study didn't open, so the dialog stays to be answered again.</summary>
    public void Retry() => AskAgain();

    protected override Task ConfirmAsync() => _model.OpenStudyAsync();

    protected override Task CancelAsync() => _model.CloseAsync();

    private static TextBlock Text(string style) => new()
    {
        Style = (Style)Application.Current.Resources[style],
        TextWrapping = TextWrapping.Wrap,
    };
}
