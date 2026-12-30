using BiblePlanner.Client.SignIn;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class SignInPageTests
{
    private const string Address = "https://example.com/authorize";
    private static readonly LoginState Asking = new([LoginProvider.GOOGLE], null, [], null, false, null, "privacy", "terms");
    private static readonly LoginState Waiting = Asking with { LoadingProvider = LoginProvider.GOOGLE, IsSigningIn = true };
    private readonly SignInPage _page = new();

    [Fact]
    public void Can_be_opened_again_only_while_the_sign_in_waits_for_it()
    {
        _page.Update(Waiting);
        Assert.Null(_page.Address);

        _page.Open(Address);
        _page.Update(Waiting);
        Assert.Equal(Address, _page.Address);

        _page.Update(Asking with { Error = LoginError.CONNECTION });
        Assert.Null(_page.Address);
    }

    [Fact]
    public void Does_not_leave_a_late_page_to_the_next_sign_in()
    {
        _page.Update(Waiting);
        _page.Update(Asking);
        _page.Open(Address);
        _page.Update(Waiting);

        Assert.Null(_page.Address);
    }
}
