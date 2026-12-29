#!/usr/bin/env bash
#
# Write a placeholder GoogleService-Info.plist for the iPhone app. Run by the xcode-build and watch-app
# jobs of .github/workflows/ios-app.yml before they build: the watch app's scheme builds the iPhone app
# that embeds it too.
#
# The real file is gitignored and only release.yml decodes it, from a secret. The app compiles without
# it, but the "Upload Crashlytics dSYMs" build phase validates it first and fails the build when it is
# missing. These values point at no Firebase project: this build never runs.
#
set -euo pipefail

cat > iosApp/iosApp/GoogleService-Info.plist <<'EOF'
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">
<plist version="1.0">
<dict>
  <key>API_KEY</key>
  <string>placeholder</string>
  <key>GCM_SENDER_ID</key>
  <string>000000000000</string>
  <key>PLIST_VERSION</key>
  <string>1</string>
  <key>BUNDLE_ID</key>
  <string>com.quare.bibleplanner.BiblePlanner</string>
  <key>PROJECT_ID</key>
  <string>placeholder</string>
  <key>GOOGLE_APP_ID</key>
  <string>1:000000000000:ios:0000000000000000000000</string>
</dict>
</plist>
EOF
