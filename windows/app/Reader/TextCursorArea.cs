using Microsoft.UI.Input;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Reader;

/// <summary>Gives the text inside it the I-beam. Only an element can set its own cursor, and a text block is sealed.</summary>
public sealed partial class TextCursorArea : Grid
{
    public TextCursorArea() => ProtectedCursor = InputSystemCursor.Create(InputSystemCursorShape.IBeam);
}
