namespace BiblePlanner.App;

/// <summary>In place of the app's, whose file is in the person's own folders.</summary>
public static class AppLog
{
    public static void Write(string text) => Console.WriteLine($"  log: {text}");
}
