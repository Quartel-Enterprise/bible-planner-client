using Microsoft.UI.Dispatching;
using Microsoft.UI.Xaml;

namespace BiblePlanner.CoverCheck;

internal static class Program
{
    /// <param name="args">The folder for a picture of each step.</param>
    [STAThread]
    private static int Main(string[] args)
    {
        WinRT.ComWrappersSupport.InitializeComWrappers();
        var result = 1;
        Application.Start(_ =>
        {
            SynchronizationContext.SetSynchronizationContext(
                new DispatcherQueueSynchronizationContext(DispatcherQueue.GetForCurrentThread()));
            var app = new CheckApp(args.FirstOrDefault() ?? ".", passed => result = passed ? 0 : 1);
            app.UnhandledException += (_, failure) => Console.WriteLine(failure.Exception);
        });
        return result;
    }
}
