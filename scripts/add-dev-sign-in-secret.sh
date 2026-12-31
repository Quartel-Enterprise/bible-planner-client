#!/bin/sh
# Writes the test accounts' secret (docs/getting-started.md) into the built Info.plist of a Debug build of the iOS, Mac
# or Apple Watch app, and removes it from any other build. Run by each app's "Add debug secrets" build phase, after
# add-app-check-debug-token.sh. Without the secret the key is absent, and the login (Connect, on the watch) then offers
# no test account.
exec "$(dirname "$0")/add-debug-plist-secret.sh" DevSignInSecret DEV_SIGN_IN_SECRET
