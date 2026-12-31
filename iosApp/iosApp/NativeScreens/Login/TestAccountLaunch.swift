#if DEBUG
import Foundation
import Shared

/// A Debug build launched with `-TestAccount free|pro` starts signed in to that test account, with no tap and no
/// Google or Apple page (docs/getting-started.md). The shared code ignores any other name, a build without the
/// developers' secret and an app that already has an account signed in. Compiled out of a release build.
enum TestAccountLaunch {
    /// Called after Koin starts. A launch without the argument, as every person's is, only reads one default.
    static func signInIfAsked() {
        guard let accountName = UserDefaults.standard.string(forKey: "TestAccount") else { return }
        TestAccountLaunchKt.signInToTestAccountAtLaunch(accountName: accountName)
    }
}
#endif
