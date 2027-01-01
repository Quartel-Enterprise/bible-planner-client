using System.Text.Json.Nodes;
using BiblePlanner.Client.Covers;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class CoverLayerOrderTests
{
    [Fact]
    public void Numbers_the_layers_from_the_front_to_the_back()
    {
        var cover = Fix("""{"layers":[{"nm":"front","ind":9},{"nm":"middle","ind":4},{"nm":"ground","ind":1}]}""");

        Assert.Equal([("front", 1), ("middle", 2), ("ground", 3)], NumbersOf(cover["layers"]));
    }

    [Fact]
    public void Keeps_each_layer_on_the_one_it_hangs_from()
    {
        var cover = Fix("""{"layers":[{"nm":"hand","ind":3,"parent":2},{"nm":"arm","ind":2,"parent":1},{"nm":"body","ind":1}]}""");

        Assert.Equal([2, 3, null], cover["layers"]!.AsArray().Select(layer => (int?)layer!["parent"]));
    }

    [Fact]
    public void Keeps_each_layer_on_the_one_that_masks_it()
    {
        var cover = Fix("""{"layers":[{"nm":"masked","ind":5,"tp":4},{"nm":"mask","ind":4,"td":1},{"nm":"ground","ind":1}]}""");

        Assert.Equal(2, (int?)cover["layers"]![0]!["tp"]);
    }

    [Fact]
    public void Drops_a_parent_no_layer_has()
    {
        var cover = Fix("""{"layers":[{"nm":"front","ind":2,"parent":7},{"nm":"ground","ind":1}]}""");

        Assert.False(cover["layers"]![0]!.AsObject().ContainsKey("parent"));
    }

    [Fact]
    public void Reads_numbers_written_with_a_fraction()
    {
        var cover = Fix("""{"layers":[{"nm":"hand","ind":2.0,"parent":1.0},{"nm":"body","ind":1.0}]}""");

        Assert.Equal(2, (int?)cover["layers"]![0]!["parent"]);
    }

    [Fact]
    public void Numbers_the_layers_of_each_asset_by_themselves()
    {
        var cover = Fix(
            """
            {"assets":[{"id":"clip","layers":[{"nm":"wave","ind":2,"parent":1},{"nm":"sea","ind":1}]},{"id":"picture"}],
            "layers":[{"nm":"only","ind":1}]}
            """);

        var clip = cover["assets"]![0]!["layers"];
        Assert.Equal([("wave", 1), ("sea", 2)], NumbersOf(clip));
        Assert.Equal(2, (int?)clip![0]!["parent"]);
        Assert.Equal([("only", 1)], NumbersOf(cover["layers"]));
    }

    [Fact]
    public void Changes_nothing_else()
    {
        const string cover = """{"v":"5.7.0","w":400,"layers":[{"nm":"front","ind":1,"ks":{"o":{"a":0,"k":37.5}}},{"nm":"ground","ind":2}]}""";

        Assert.True(JsonNode.DeepEquals(JsonNode.Parse(cover), Fix(cover)));
    }

    private static JsonObject Fix(string json) => JsonNode.Parse(CoverLayerOrder.Fix(json))!.AsObject();

    private static IEnumerable<(string, int)> NumbersOf(JsonNode? layers) =>
        layers!.AsArray().Select(layer => ((string)layer!["nm"]!, (int)layer["ind"]!));
}
