namespace BiblePlanner.Client.SignIn;

/// <summary>
/// The provider's page while a sign-in waits for it, to open again when it was closed by accident. Its address carries the
/// sign-in, so it is never logged nor kept past the wait.
/// </summary>
public sealed class SignInPage
{
    private bool _isWaiting;

    /// <summary>Null when there is no page to open again.</summary>
    public string? Address { get; private set; }

    public void Update(LoginState state)
    {
        _isWaiting = state.LoadingProvider is not null;
        if (!_isWaiting) Address = null;
    }

    /// <summary>One that comes once the wait is over is of no use to the next sign-in, which has its own.</summary>
    public void Open(string address)
    {
        if (_isWaiting) Address = address;
    }
}
