using Microsoft.UI.Xaml;
using Microsoft.Windows.AppLifecycle;

namespace BiblePlanner.App;

public partial class App : Application
{
    private MainWindow? _window;

    public App()
    {
        InitializeComponent();
        UnhandledException += (_, args) =>
        {
            AppLog.Write($"The app stopped: {args.Message} {args.Exception}");
            _window?.ReportCrash(args.Exception, args.Message);
        };
        // What ends the app off the UI thread, which never reaches the handler above. One told by both is sent once.
        AppDomain.CurrentDomain.UnhandledException += (_, args) =>
        {
            if (args.ExceptionObject is Exception exception) _window?.ReportCrash(exception);
        };
    }

    /// <summary>The app was opened again while this one runs.</summary>
    /// <param name="address">What it was opened with, null when by itself.</param>
    public void ShowAgain(Uri? address)
    {
        _window?.ShowAgain();
        _window?.Open(address);
    }

    protected override void OnLaunched(LaunchActivatedEventArgs args)
    {
        _window = new MainWindow();
        _window.Present();
        _window.Open(Program.AddressOf(AppInstance.GetCurrent().GetActivatedEventArgs()));
    }
}
