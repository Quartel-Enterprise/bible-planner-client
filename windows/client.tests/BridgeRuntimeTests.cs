using BiblePlanner.Client.Bridge;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class BridgeRuntimeTests : IDisposable
{
    private readonly string _folder = Directory.CreateTempSubdirectory("bible-planner-tests").FullName;

    public void Dispose() => Directory.Delete(_folder, recursive: true);

    [Fact]
    public void Gives_an_installed_app_no_debug_token_and_no_test_account()
    {
        Directory.CreateDirectory(Path.Combine(_folder, "bridge"));
        var java = Directory.CreateDirectory(Path.Combine(_folder, "runtime", "bin")).FullName;
        File.WriteAllText(Path.Combine(java, "java.exe"), "");

        var runtime = BridgeRuntime.Find(_folder);

        Assert.Equal(new BridgeRuntime(Path.Combine(java, "java.exe"), Path.Combine(_folder, "bridge")), runtime);
        Assert.False(runtime.IsDevelopment);
        Assert.DoesNotContain(
            BridgeProcess.ArgumentsFor(runtime, "bridge.args", classArchive: null),
            argument => argument.StartsWith("-Dbibleplanner.devSignIn=", StringComparison.Ordinal));
    }

    [Fact]
    public void Gives_a_development_build_the_token_and_the_test_accounts_beside_its_jars()
    {
        var build = Path.Combine(_folder, "windows", "bridge", "build");
        Directory.CreateDirectory(Path.Combine(build, "bridge-runtime"));
        var app = Directory.CreateDirectory(Path.Combine(_folder, "windows", "app", "bin")).FullName;

        var runtime = BridgeRuntime.Find(app);

        Assert.Equal(Path.Combine(build, "bridge-runtime"), runtime.JarFolder);
        Assert.Equal(Path.Combine(build, "app-check-debug.properties"), runtime.AppCheckDebugFile);
        Assert.Equal(Path.Combine(build, "dev-sign-in.properties"), runtime.DevSignInFile);
        Assert.True(runtime.IsDevelopment);
    }

    [Fact]
    public void Says_the_bridge_is_not_built() =>
        Assert.Throws<FileNotFoundException>(() => BridgeRuntime.Find(_folder));

    [Fact]
    public void Keeps_the_sockets_of_an_installed_app_out_of_the_temporary_folder()
    {
        var arguments = BridgeProcess.ArgumentsFor(new BridgeRuntime("java.exe", _folder), "bridge.args", classArchive: null);

        var folder = arguments.Single(argument => argument.StartsWith("-Djdk.net.unixdomain.tmpdir=", StringComparison.Ordinal)).Split('=')[1];
        Assert.False(Directory.Exists(folder));
    }

    [Fact]
    public void Names_its_own_files_without_their_folder_which_java_may_not_read()
    {
        var log = Path.Combine(_folder, "Иван", "bridge.args");

        var arguments = BridgeProcess.ArgumentsFor(new BridgeRuntime("java.exe", _folder), log, classArchive: null).ToList();

        Assert.Contains("@bridge.args", arguments);
        Assert.DoesNotContain(arguments, argument => argument.Contains("Иван", StringComparison.Ordinal));
    }

    [Fact]
    public void Finds_the_database_library_beside_the_jars()
    {
        var arguments = BridgeProcess.ArgumentsFor(new BridgeRuntime("java.exe", _folder), "bridge.args", classArchive: null);

        Assert.Contains($"-Dandroidx.sqlite.driver.bundled.path={_folder}", arguments);
    }

    [Fact]
    public void Goes_through_the_proxy_windows_is_set_to()
    {
        var arguments = BridgeProcess.ArgumentsFor(
            new BridgeRuntime("java.exe", _folder), "bridge.args", classArchive: null, new SystemProxy("proxy.example", 8080)).ToList();

        Assert.Contains("-Dhttps.proxyHost=proxy.example", arguments);
        Assert.Contains("-Dhttps.proxyPort=8080", arguments);
    }

    [Fact]
    public void Starts_a_development_build_as_one_with_its_token_and_its_test_accounts()
    {
        var runtime = new BridgeRuntime("java.exe", _folder, "token.properties", "accounts.properties", IsDevelopment: true);

        var arguments = BridgeProcess.ArgumentsFor(runtime, "bridge.args", classArchive: null).ToList();

        Assert.Contains("-Dbibleplanner.debug=true", arguments);
        Assert.Contains("-Dbibleplanner.appCheckDebug=token.properties", arguments);
        Assert.Contains("-Dbibleplanner.devSignIn=accounts.properties", arguments);
        Assert.Equal(["@bridge.args", "com.quare.bibleplanner.windows.bridge.MainKt"], arguments[^2..]);
    }
}
