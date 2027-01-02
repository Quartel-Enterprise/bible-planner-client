using BiblePlanner.Client.Bridge;
using Microsoft.UI.Dispatching;
using Microsoft.UI.Xaml;
using Microsoft.Windows.AppLifecycle;
using Windows.ApplicationModel.Activation;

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
        var instance = AppInstance.FindOrRegisterForKey(
            "data:" + Environment.GetEnvironmentVariable("APPDATA")?.ToUpperInvariant());
        if (!instance.IsCurrent)
        {
            var launch = AppInstance.GetCurrent().GetActivatedEventArgs();
            ForegroundWindow.Allow(instance.ProcessId);
            // Off this thread, which the call would otherwise need free to finish.
            Task.Run(() => instance.RedirectActivationToAsync(launch).AsTask()).Wait();
            return;
        }

        Application.Start(_ =>
        {
            var queue = DispatcherQueue.GetForCurrentThread();
            SynchronizationContext.SetSynchronizationContext(new DispatcherQueueSynchronizationContext(queue));
            var app = new App();
            instance.Activated += (_, launch) =>
            {
                var address = AddressOf(launch);
                queue.TryEnqueue(() => app.ShowAgain(address));
            };
        });
    }

    /// <summary>The address the app was opened with, as a clicked notification has, or null.</summary>
    internal static Uri? AddressOf(AppActivationArguments launch) =>
        launch.Kind == ExtendedActivationKind.Protocol ? (launch.Data as IProtocolActivatedEventArgs)?.Uri : null;
}
