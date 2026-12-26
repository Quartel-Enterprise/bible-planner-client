using System.Text.Json;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Bridge;
using BiblePlanner.Client.ReadingPlan;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class ContractTests
{
    [Fact]
    public void Reads_the_plan_the_bridge_writes()
    {
        var state = Read<ReadingPlanState>("reading-plan-state.json");

        Assert.Equal(ReadingPlanType.BOOKS, state.Plan);
        Assert.Equal(2, state.ScrollToWeekNumber);
        Assert.Equal(PlanMode.OnTrack, state.Loaded!.Status.Mode);
        Assert.Equal(new DateOnly(2026, 12, 26), state.Loaded.Status.NextDay!.PlannedReadDate);
        var day = Assert.Single(Assert.Single(Assert.Single(state.Loaded.Sections).Weeks).Days);
        Assert.True(day.IsRead);
        Assert.Equal(new PassageState("GEN", "1-3"), Assert.Single(day.Passages));
    }

    [Fact]
    public void Reads_the_app_state_the_bridge_writes()
    {
        var state = Read<AppState>("app-state.json");

        Assert.Equal(AppTheme.DARK, state.Theme);
        Assert.Equal("pt-BR", state.Locale);
        Assert.Equal("GEN in PORTUGUESE_BRAZIL", state.BookNames["GEN"]);
    }

    [Fact]
    public void Writes_the_events_the_bridge_reads()
    {
        object[] events =
        [
            ReadingPlanEvents.SelectPlan(ReadingPlanType.BOOKS),
            ReadingPlanEvents.SelectPlan(ReadingPlanType.CHRONOLOGICAL),
            ReadingPlanEvents.ToggleWeek(3),
            ReadingPlanEvents.ToggleDayRead(weekNumber: 1, dayNumber: 2),
            ReadingPlanEvents.ToggleUpcoming,
            ReadingPlanEvents.ToggleCompleted,
            ReadingPlanEvents.SkipToToday,
            ReadingPlanEvents.ScrollToWeekCompleted,
            ReadingPlanEvents.FlashCompleted,
        ];

        var lines = events.Select(screenEvent => JsonSerializer.Serialize(screenEvent, BridgeJson.Options));

        Assert.Equal(File.ReadAllLines(PathOf("reading-plan-events.jsonl")), lines);
    }

    [Fact]
    public void Refuses_a_state_without_a_field()
    {
        Assert.Throws<JsonException>(() =>
            JsonSerializer.Deserialize<AppState>("""{"theme":"DARK","locale":"en"}""", BridgeJson.Options));
    }

    private static T Read<T>(string file) =>
        JsonSerializer.Deserialize<T>(File.ReadAllText(PathOf(file)), BridgeJson.Options)!;

    private static string PathOf(string file) => Path.Combine(AppContext.BaseDirectory, "contract", file);
}
