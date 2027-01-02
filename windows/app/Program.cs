using BiblePlanner.App.Notifications;
using BiblePlanner.App.Reminders;
using BiblePlanner.Client.Bridge;
using BiblePlanner.Client.Reminders;
using Microsoft.UI.Dispatching;
using Microsoft.UI.Xaml;
using Microsoft.Windows.AppLifecycle;

namespace BiblePlanner.App;

/// <summary>
/// Keeps one app per data folder: a second one would run a second process of the shared code on the same database. It
/// hands its launch to the first and ends.
/// </summary>
public static class Program
{
    [STAThread]
    private static void Main(string[] arguments)
    {
        var makesClassArchive = BridgeProcess.MakesClassArchive(
            arguments, () => BridgeRuntime.Find(AppContext.BaseDirectory), AppLog.PathOf("bridge.log"));
        if (makesClassArchive) return;
        WinRT.ComWrappersSupport.InitializeComWrappers();
        // The folder the shared code keeps the data in, which an automated run points elsewhere.
        var key = "data:" + Environment.GetEnvironmentVariable("APPDATA")?.ToUpperInvariant();
        var instance = AppInstance.FindOrRegisterForKey(key);
        var launch = AppInstance.GetCurrent().GetActivatedEventArgs();
        if (!instance.IsCurrent)
        {
            ForegroundWindow.Allow(instance.ProcessId);
            // Off this thread, which the call would otherwise need free to finish.
            Task.Run(() => instance.RedirectActivationToAsync(launch).AsTask()).Wait();
            return;
        }

        var launches = new Launches();
        instance.Activated += (_, next) => launches.Add(Toasts.Read(next));
        launches.Add(Toasts.Read(launch));
        // A reminder's button that needs no window ends here. Off this thread, which has no queue to come back to.
        while (!Task.Run(() => launches.AnswerAsync(WindowlessAnswers.SendAsync)).GetAwaiter().GetResult())
        {
            // No other launch is handed over from here on, and one that was just now still counts.
            instance.UnregisterKey();
            // Another copy may have opened in that instant, and two can't use the data: what was handed over is then dropped.
            if (!launches.IsWaiting || !AppInstance.FindOrRegisterForKey(key).IsCurrent) return;
        }

        Application.Start(_ =>
        {
            var queue = DispatcherQueue.GetForCurrentThread();
            SynchronizationContext.SetSynchronizationContext(new DispatcherQueueSynchronizationContext(queue));
            var app = new App(launches);
            launches.Connect(link => queue.TryEnqueue(() => app.ShowAgain(link)));
        });
    }
}
