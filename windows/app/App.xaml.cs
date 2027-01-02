using BiblePlanner.Client.Reminders;
using Microsoft.UI.Xaml;

namespace BiblePlanner.App;

public partial class App : Application
{
    private readonly Launches _launches;
    private MainWindow? _window;

    internal App(Launches launches)
    {
        _launches = launches;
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
    /// <param name="link">What was pressed in a notification, null when it was opened by anything else.</param>
    public void ShowAgain(NotificationLink? link)
    {
        // A button that needs no window leaves it where it is.
        if (link is not { IsWindowless: true }) _window?.ShowAgain();
        if (link is not null) _window?.Press(link);
    }

    protected override void OnLaunched(LaunchActivatedEventArgs args)
    {
        _window = new MainWindow();
        _window.Present();
        if (_launches.Link is { } link) _window.Press(link);
        foreach (var answer in _launches.TakeAnswers()) _window.Press(answer);
    }
}
