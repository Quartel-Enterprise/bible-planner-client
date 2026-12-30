namespace BiblePlanner.Client.App;

/// <summary>What the app hands Windows to open, which would start any program registered for another kind of address.</summary>
public static class OpenableAddress
{
    /// <summary>The app's own review form in the Microsoft Store, as the shared GetAppReviewLinkUseCase writes it (store-review-link.txt, of the contract).</summary>
    public const string StoreReview = "ms-windows-store://review/?ProductId=9PLK9PWG0G7W";

    /// <summary>A web page and the review form, and nothing else, another page of the Store included.</summary>
    public static bool Allows(Uri address) => address.Scheme == Uri.UriSchemeHttps || address.OriginalString == StoreReview;
}
