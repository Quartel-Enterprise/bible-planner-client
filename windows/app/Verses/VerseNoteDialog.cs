using BiblePlanner.App.Dialogs;
using BiblePlanner.Client;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Verses;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;
using Windows.UI.Text;

namespace BiblePlanner.App.Verses;

/// <summary>The note of a passage, and the question before it is deleted, which takes the note's place.</summary>
public sealed partial class VerseNoteDialog : RouteDialog
{
    private readonly AppTexts _texts;
    private readonly Func<object, Task> _send;
    private readonly EchoedText _echoedText = new();
    private readonly TextBlock _reference = new() { TextWrapping = TextWrapping.Wrap };
    private readonly TextBlock _quote = new()
    {
        FontStyle = FontStyle.Italic,
        MaxLines = 4,
        TextTrimming = TextTrimming.CharacterEllipsis,
        TextWrapping = TextWrapping.Wrap,
    };
    private readonly TextBox _box = new()
    {
        AcceptsReturn = true,
        MinHeight = 160,
        MaxHeight = 320,
        TextWrapping = TextWrapping.Wrap,
    };
    private readonly TextBlock _question = new() { TextWrapping = TextWrapping.Wrap };
    private readonly StackPanel _editor;
    private bool? _isConfirming;
    private bool _isDeleting;

    public VerseNoteDialog(AppTexts texts, Func<object, Task> send)
    {
        (_texts, _send) = (texts, send);
        var strings = texts.Strings;
        _box.PlaceholderText = strings.Get("verse_note_placeholder");
        AutomationProperties.SetName(_box, strings.Get("verse_note_title"));
        _question.Text = strings.Get("verse_note_delete_body");
        _reference.Style = (Style)Application.Current.Resources["BodyStrongTextBlockStyle"];
        _editor = new StackPanel { Width = 420, Spacing = 12, Children = { _reference, _quote, _box } };
        _box.TextChanged += async (_, _) =>
        {
            var text = LineBreaks.Normalize(_box.Text);
            // Showing a note is no change of it, however its lines end.
            if (text != LineBreaks.Normalize(_echoedText.Text) && _echoedText.Change(text))
            {
                await _send(VerseNoteEvents.ChangeText(text));
            }
        };
    }

    public void Update(VerseNoteState state)
    {
        // The note comes back for a moment while it is deleted, and then the dialog closes.
        if (_isDeleting && !state.IsConfirmingDelete)
        {
            _isConfirming = false;
            IsPrimaryButtonEnabled = false;
            AskAgain();
            return;
        }
        _isDeleting = false;
        var strings = _texts.Strings;
        var reference = _texts.Reference(state.BookId, state.ChapterNumber, state.VerseNumbers);
        _reference.Text = state.IsPhraseQuote ? strings.Get("verse_note_phrase_reference", reference) : reference;
        _quote.Text = AppTexts.Quoted(state.Quote);
        _echoedText.Sync(state.Text);
        if (LineBreaks.Normalize(_box.Text) != LineBreaks.Normalize(_echoedText.Text))
        {
            _box.Text = _echoedText.Text;
            // To go on writing: a new text leaves the cursor at its start.
            _box.SelectionStart = _box.Text.Length;
        }
        // Asking and going back to the note are answers this dialog stays open after.
        if (_isConfirming != state.IsConfirmingDelete) AskAgain();
        _isConfirming = state.IsConfirmingDelete;
        Content = state.IsConfirmingDelete ? _question : _editor;
        Title = state.IsConfirmingDelete ? strings.Get("verse_note_delete_title", reference)
            : strings.Get(state.IsExisting ? "verse_note_edit_title" : "verse_note_title");
        PrimaryButtonText = strings.Get(state.IsConfirmingDelete ? "verse_note_delete_confirm" : "verse_note_save");
        IsPrimaryButtonEnabled = state.IsConfirmingDelete || state.IsSaveEnabled;
        SecondaryButtonText = state is { IsExisting: true, IsConfirmingDelete: false }
            ? strings.Get("verse_note_delete")
            : "";
        CloseButtonText = strings.Get("verse_note_delete_cancel");
        DefaultButton = state.IsConfirmingDelete ? ContentDialogButton.Close : ContentDialogButton.Primary;
    }

    protected override Task ConfirmAsync()
    {
        _isDeleting = _isConfirming == true;
        return _send(_isDeleting ? VerseNoteEvents.ConfirmDelete : VerseNoteEvents.Save);
    }

    protected override Task ChooseOtherAsync() => _send(VerseNoteEvents.Delete);

    protected override Task CancelAsync() =>
        _send(_isConfirming == true ? VerseNoteEvents.CancelDelete : VerseNoteEvents.Dismiss);
}
