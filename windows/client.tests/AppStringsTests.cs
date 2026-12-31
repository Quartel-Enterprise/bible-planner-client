using BiblePlanner.Client.Localization;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class AppStringsTests
{
    [Fact]
    public void Gives_a_text_in_pieces_with_its_arguments_apart()
    {
        Assert.Equal(
            [new TextPiece("Inspirada em ", null), new("Rute 3:15", 0), new(" e ", null), new("4:17", 1)],
            new AppStrings("pt-BR").GetPieces("windows_cover_passages_2", "Rute 3:15", "4:17"));
    }

    [Fact]
    public void Gives_the_words_after_the_last_argument_too()
    {
        Assert.Equal(
            [new TextPiece("Chapter ", null), new("3", 0), new(" of ", null), new("7", 1)],
            new AppStrings("en").GetPieces("books_search_passage_chapter", 3, 7));
    }
}
