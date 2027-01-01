using BiblePlanner.Client.Bridge;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class ClassArchiveTests : IDisposable
{
    private readonly string _folder = Directory.CreateTempSubdirectory("bible-planner-tests").FullName;
    private readonly string _jar;
    private readonly BridgeRuntime _runtime;

    public ClassArchiveTests()
    {
        var jars = Directory.CreateDirectory(Path.Combine(_folder, "bridge")).FullName;
        _jar = Path.Combine(jars, "bridge.jar");
        File.WriteAllText(_jar, "jar");
        var java = Path.Combine(_folder, "java.exe");
        File.WriteAllText(java, "not a program");
        _runtime = new BridgeRuntime(java, jars);
    }

    public void Dispose() => Directory.Delete(_folder, recursive: true);

    [Fact]
    public void Lists_the_classes_in_the_first_run_and_keeps_the_jvm_off_stdout()
    {
        var arguments = BridgeProcess.ArgumentsFor(_runtime, "bridge.args", Open()).ToList();

        Assert.Contains("-Xlog:disable", arguments);
        Assert.Contains(arguments, argument => argument.StartsWith("-XX:DumpLoadedClassList=", StringComparison.Ordinal));
        Assert.DoesNotContain(arguments, IsUseOfArchive);
        Assert.DoesNotContain("-Dbibleplanner.debug=true", arguments);
    }

    [Fact]
    public void Starts_from_the_archive_once_there_is_one()
    {
        var archive = ListedFile().Replace(".lst.part", ".jsa", StringComparison.Ordinal);
        File.WriteAllText(archive, "archive");

        var arguments = Open().Arguments().ToList();

        Assert.Contains($"-XX:SharedArchiveFile={Path.GetFileName(archive)}", arguments);
        Assert.DoesNotContain(arguments, IsListing);
        Assert.False(Open().KeepClassList());
    }

    [Fact]
    public void Keeps_the_list_of_a_run_that_ended_well()
    {
        var list = ListedFile();
        File.WriteAllText(list, "classes");

        Assert.True(Open().KeepClassList());
        Assert.DoesNotContain(Open().Arguments(), IsListing);
    }

    [Fact]
    public void Stops_trying_where_the_archive_cannot_be_made()
    {
        var list = Path.ChangeExtension(ListedFile(), null);
        File.WriteAllText(list, "classes");
        File.SetLastWriteTimeUtc(list, DateTime.UtcNow.AddDays(-8));

        Assert.False(Open().KeepClassList());
    }

    [Fact]
    public void Keeps_the_list_of_a_run_that_lasted_longer_than_the_trying_time()
    {
        var list = ListedFile();
        File.WriteAllText(list, "classes");
        File.SetLastWriteTimeUtc(list, DateTime.UtcNow.AddDays(-8));

        Assert.True(Open().KeepClassList());
    }

    [Fact]
    public void Lists_again_after_a_run_that_was_cut_short()
    {
        File.WriteAllText(ListedFile(), "classes");

        Assert.Contains(Open().Arguments(), IsListing);
    }

    [Fact]
    public void Starts_over_after_an_update()
    {
        var old = Path.ChangeExtension(ListedFile(), null);
        File.WriteAllText(old, "classes");
        File.SetAttributes(old, FileAttributes.ReadOnly);
        File.WriteAllText(_jar, "a newer jar");

        Assert.Contains(Open().Arguments(), IsListing);
        Assert.False(File.Exists(old));
    }

    [Fact]
    public void Never_uses_an_archive_the_jvm_did_not_finish()
    {
        // A program that is on every computer of its system, and that fails with the JVM's arguments and says why.
        var program = OperatingSystem.IsWindows() ? Path.Combine(Environment.SystemDirectory, "where.exe") : "/bin/cat";
        var failing = _runtime with { JavaExecutable = program };
        var archive = ClassArchive.Open(failing, _folder, Path.Combine(_folder, "bridge.args"));
        var name = Path.GetFileName(archive.Arguments().Single(IsListing).Split('=')[1]).Replace(".lst.part", "", StringComparison.Ordinal);
        File.WriteAllText(Path.Combine(_folder, name + ".new"), "half an archive");

        File.WriteAllText(Path.Combine(_folder, name + ".lst"), "classes");

        archive.Make();

        Assert.False(File.Exists(Path.Combine(_folder, name + ".jsa")));
        Assert.NotEmpty(File.ReadAllText(Path.Combine(_folder, name + ".log")));
    }

    [Fact]
    public void Makes_one_archive_at_a_time()
    {
        var name = Path.GetFileName(ListedFile()).Replace(".lst.part", "", StringComparison.Ordinal);
        var unfinished = Path.Combine(_folder, name + ".new");
        File.WriteAllText(unfinished, "what the other process has so far");
        File.WriteAllText(Path.Combine(_folder, name + ".lst"), "classes");
        using var other = new FileStream(Path.Combine(_folder, name + ".lock"), FileMode.Create, FileAccess.Write, FileShare.None);

        Open().Make();

        Assert.True(File.Exists(unfinished));
    }

    [Fact]
    public void Opens_the_app_unless_it_was_started_for_the_archive()
    {
        var log = Path.Combine(_folder, "bridge.log");

        Assert.False(BridgeProcess.MakesClassArchive([], () => _runtime, log));
        Assert.False(BridgeProcess.MakesClassArchive(["bibleplanner-windows://reminder"], () => _runtime, log));
        Assert.True(BridgeProcess.MakesClassArchive([ClassArchive.MakeArgument], () => _runtime, log));
    }

    private ClassArchive Open() => ClassArchive.Open(_runtime, _folder, Path.Combine(_folder, "bridge.args"));

    private string ListedFile() => Path.Combine(_folder, Open().Arguments().Single(IsListing).Split('=')[1]);

    private static bool IsListing(string argument) => argument.StartsWith("-XX:DumpLoadedClassList=", StringComparison.Ordinal);

    private static bool IsUseOfArchive(string argument) => argument.StartsWith("-XX:SharedArchiveFile=", StringComparison.Ordinal);
}
