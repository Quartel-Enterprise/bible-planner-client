using System.Text.Json;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Bridge;
using BiblePlanner.Client.Localization;

namespace BiblePlanner.Client.Tests;

/// <summary>Stands for the shared code: keeps the events a model sends, as they are written.</summary>
internal sealed class Recorder
{
    public List<string> Sent { get; } = [];

    public Task SendAsync(object screenEvent)
    {
        Sent.Add(JsonSerializer.Serialize(screenEvent, BridgeJson.Options));
        return Task.CompletedTask;
    }

    public static AppTexts Texts(string locale = "en") => new(
        new AppStrings(locale),
        new Dictionary<string, string> { ["GEN"] = "Genesis", ["EXO"] = "Exodus" },
        new Dictionary<string, string>(),
        new Dictionary<string, string>(),
        "support@example.com");
}
