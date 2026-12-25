using Microsoft.UI.Xaml;

namespace BiblePlanner.App;

public partial class App : Application
{
    private MainWindow? _window;

    public App() => InitializeComponent();

    protected override void OnLaunched(LaunchActivatedEventArgs args)
    {
        _window = new MainWindow();
        // An automated run must not take the focus from what the person is doing.
        if (_window.TestArea is null) _window.Activate();
        else _window.AppWindow.Show(activateWindow: false);
    }
}
