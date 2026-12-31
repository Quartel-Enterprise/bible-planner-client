using Microsoft.UI.Xaml;

namespace BiblePlanner.CoverCheck;

internal sealed partial class CheckApp(string folder, Action<bool> onEnd) : Application
{
    protected override async void OnLaunched(LaunchActivatedEventArgs args)
    {
        var passed = false;
        try
        {
            passed = await new CoverChecks(folder).RunAsync();
        }
        catch (Exception exception)
        {
            Console.WriteLine(exception);
        }
        onEnd(passed);
        Exit();
    }
}
