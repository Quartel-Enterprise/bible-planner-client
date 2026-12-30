using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App;

/// <summary>Shows one of the icons that Windows' own font doesn't have.</summary>
public sealed partial class DrawnIcon : UserControl
{
    private Drawing _drawing;

    public DrawnIcon() => InitializeComponent();

    /// <summary>
    /// Drawn as soon as it is set, since a parent's x:Bind can set it after this control's own bindings have run.
    /// </summary>
    public Drawing Drawing
    {
        get => _drawing;
        set
        {
            _drawing = value;
            Picture.Data = Drawings.Of(value);
        }
    }
}
