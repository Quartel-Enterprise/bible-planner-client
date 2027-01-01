using System.Text.Json.Nodes;

namespace BiblePlanner.Client.Covers;

/// <summary>Numbers the layers of a cover's file in the order they are in, the front one first.</summary>
/// <remarks>
/// A Lottie file lists its layers from the front to the back, and its numbers only say which layer another one hangs from.
/// Lottie-Windows stacks them by their numbers instead, and the covers count from the back: it drew the ground over all the rest.
/// </remarks>
public static class CoverLayerOrder
{
    private const string Number = "ind";

    // The numbers a layer names others by: the one it hangs from, and the one that masks it.
    private static readonly string[] References = ["parent", "tp"];

    public static string Fix(string json)
    {
        if (JsonNode.Parse(json) is not JsonObject cover) return json;
        Renumber(cover);
        foreach (var asset in cover["assets"] as JsonArray ?? []) Renumber(asset as JsonObject);
        return cover.ToJsonString();
    }

    private static void Renumber(JsonObject? owner)
    {
        if (owner?["layers"] is not JsonArray list) return;
        var layers = list.OfType<JsonObject>().ToArray();
        var places = new Dictionary<int, int>();
        for (var place = 0; place < layers.Length; place++)
        {
            if (NumberOf(layers[place], Number) is { } number) places.TryAdd(number, place + 1);
        }
        for (var place = 0; place < layers.Length; place++)
        {
            layers[place][Number] = place + 1;
            foreach (var reference in References)
            {
                if (!layers[place].ContainsKey(reference)) continue;
                // A number no layer has would otherwise name whichever one now has it.
                if (NumberOf(layers[place], reference) is { } named && places.TryGetValue(named, out var namedPlace)) layers[place][reference] = namedPlace;
                else layers[place].Remove(reference);
            }
        }
    }

    // Lottie's numbers can be written as 3.0, which an int can't be read from.
    private static int? NumberOf(JsonObject layer, string name) =>
        layer[name] is JsonValue value && value.TryGetValue(out double number) ? (int)number : null;
}
