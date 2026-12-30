namespace BiblePlanner.Client.Bridge;

/// <summary>The java and the jars the shared code runs with.</summary>
/// <param name="AppCheckDebugFile">What a development build proves itself to the server with. An installed app has none.</param>
/// <param name="DevSignInFile">What a development build signs in to a test account with. An installed app has none.</param>
/// <param name="IsDevelopment">Whether the app runs from a checkout, where what is bought is never charged.</param>
public sealed record BridgeRuntime(
    string JavaExecutable,
    string JarFolder,
    string? AppCheckDebugFile = null,
    string? DevSignInFile = null,
    bool IsDevelopment = false)
{
    /// <summary>The classpath as java's argument files take it, where a backslash escapes the next character.</summary>
    public string ClasspathArgument
    {
        get
        {
            var jars = Directory.GetFiles(JarFolder, "*.jar").Order(StringComparer.Ordinal);
            return $"-cp \"{string.Join(Path.PathSeparator, jars).Replace(@"\", @"\\", StringComparison.Ordinal)}\"";
        }
    }

    /// <summary>What the installer puts beside the app or, in a checkout, what Gradle built and the developer's JDK.</summary>
    public static BridgeRuntime Find(string appFolder)
    {
        var installed = new BridgeRuntime(
            Path.Combine(appFolder, "runtime", "bin", "java.exe"),
            Path.Combine(appFolder, "bridge"));
        if (File.Exists(installed.JavaExecutable) && Directory.Exists(installed.JarFolder)) return installed;

        for (var folder = new DirectoryInfo(appFolder); folder is not null; folder = folder.Parent)
        {
            var build = Path.Combine(folder.FullName, "windows", "bridge", "build");
            var jars = Path.Combine(build, "bridge-runtime");
            if (!Directory.Exists(jars)) continue;
            return new BridgeRuntime(
                FindDeveloperJava(),
                jars,
                Path.Combine(build, "app-check-debug.properties"),
                Path.Combine(build, "dev-sign-in.properties"),
                IsDevelopment: true);
        }
        throw new FileNotFoundException("The bridge isn't built. Run: gradlew :windows:bridge:bridgeRuntime");
    }

    private static string FindDeveloperJava()
    {
        var home = Environment.GetEnvironmentVariable("JAVA_HOME");
        return string.IsNullOrEmpty(home) ? "java.exe" : Path.Combine(home, "bin", "java.exe");
    }
}
