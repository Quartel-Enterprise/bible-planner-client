using System.Text.Json;
using System.Text.Json.Serialization;

namespace BiblePlanner.Client.Bridge;

public static class BridgeJson
{
    // Enums cross by their Kotlin name, which the C# enums repeat. A field Kotlin stops sending fails here, not later.
    public static readonly JsonSerializerOptions Options = new(JsonSerializerDefaults.Web)
    {
        Converters = { new JsonStringEnumConverter() },
        RespectRequiredConstructorParameters = true,
        RespectNullableAnnotations = true,
    };
}
