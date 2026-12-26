using Microsoft.UI.Xaml;

namespace BiblePlanner.App;

public partial class App : Application
{
    private MainWindow? _window;

    public App()
    {
        InitializeComponent();
        UnhandledException += (_, args) => AppLog.Write($"The app stopped: {args.Message} {args.Exception}");
    }

    /// <summary>The app was opened again while this one runs.</summary>
    public void ShowAgain() => _window?.ShowAgain();

    protected override void OnLaunched(LaunchActivatedEventArgs args)
    {
        _window = new MainWindow();
        _window.Present();
    }
}
