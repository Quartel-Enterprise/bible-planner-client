using Microsoft.UI.Xaml;

namespace BiblePlanner.App;

public partial class App : Application
{
    private MainWindow? _window;

    public App() => InitializeComponent();

    /// <summary>The app was opened again while this one runs.</summary>
    public void ShowAgain() => _window?.ShowAgain();

    protected override void OnLaunched(LaunchActivatedEventArgs args)
    {
        _window = new MainWindow();
        _window.Present();
    }
}
