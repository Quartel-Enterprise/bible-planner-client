namespace BiblePlanner.Client.Bridge;

/// <summary>The java and the jars the shared code runs with.</summary>
public sealed record BridgeRuntime(string JavaExecutable, string JarFolder)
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
            var jars = Path.Combine(folder.FullName, "windows", "bridge", "build", "bridge-runtime");
            if (Directory.Exists(jars)) return new BridgeRuntime(FindDeveloperJava(), jars);
        }
        throw new FileNotFoundException("The bridge isn't built. Run: gradlew :windows:bridge:bridgeRuntime");
    }

    private static string FindDeveloperJava()
    {
        var home = Environment.GetEnvironmentVariable("JAVA_HOME");
        return string.IsNullOrEmpty(home) ? "java.exe" : Path.Combine(home, "bin", "java.exe");
    }
}
