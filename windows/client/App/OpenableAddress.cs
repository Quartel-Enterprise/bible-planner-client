namespace BiblePlanner.Client.App;

/// <summary>What the app hands Windows to open, which would start any program registered for another kind of address.</summary>
public static class OpenableAddress
{
    /// <summary>The app's own review form in the Microsoft Store, as the shared GetAppReviewLinkUseCase writes it (store-review-link.txt, of the contract).</summary>
    public const string StoreReview = "ms-windows-store://review/?ProductId=9PLK9PWG0G7W";

    public static readonly Uri WiFiSettings = new("ms-settings:network-wifi");

    public static readonly Uri DateAndTimeSettings = new("ms-settings:dateandtime");

    public static readonly Uri StorageSettings = new("ms-settings:storagesense");

    /// <summary>
    /// Windows' own address for a network that wants a sign-in: it answers with the network's page. It has to be a plain
    /// one, which such a network can answer.
    /// </summary>
    public static readonly Uri NetworkSignIn = new("http://www.msftconnecttest.com/redirect");

    /// <summary>
    /// A web page, the review form, the pages of Windows' settings that fix a failure and the network's sign-in, and
    /// nothing else, another page of the Store or of the settings included.
    /// </summary>
    public static bool Allows(Uri address) =>
        address.Scheme == Uri.UriSchemeHttps
        || address.OriginalString == StoreReview
        || address == WiFiSettings
        || address == DateAndTimeSettings
        || address == StorageSettings
        || address == NetworkSignIn;
}
