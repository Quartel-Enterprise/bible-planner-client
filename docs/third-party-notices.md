# Third-party notices

Some licenses require the app to ship a notice and the license text with every copy (LGPL, MPL, an
Apache `NOTICE` file, BSD, MIT). Of the apps the project ships, three carry such a library: the Apple Watch one, `libwebp`, the
iPhone, iPad and Mac one, `lottie-ios`, and the Windows one, several, all below.

[JLayer](http://www.javazoom.net/javalayer/javalayer.html) (`javazoom:jlayer`, LGPL 2.1) decodes
chapter listening MP3s on the JVM target, which runs the tests and `agent-cli`. Neither is distributed, so it needs no notice.
The process of the [Windows app](architecture/windows-app.md) runs on the JVM too, but leaves it out (`runtimeClasspath` in
`windows/bridge/build.gradle.kts`): Windows' own player plays there. Android, iOS, macOS and the web don't use it.

The Windows installer carries a Java of its own, made from Eclipse Temurin (OpenJDK: GPL 2.0 with the Classpath Exception, which
lets an app of any license ship it). The package's `runtime/legal` has the license and the notices of each module, from `jlink`, and
where the source is (`SOURCE.txt`, from the `javaRuntime` task): keep that folder.

When a library with such a license reaches an app that ships, that app must carry its notice, the
verbatim license text and, for an LGPL library, its source or a written offer, in every copy: add
them to the app's bundle and update this page with where they live. LGPL libraries must also stay
replaceable: ship them unmodified as their own library, never shaded or merged into another one.

The Instagram glyph of the Profile tab's "Instagram" row is the `instagram` icon of
[Material Design Icons](https://github.com/Templarian/MaterialDesign) (Pictogrammers Free License:
icons under Apache 2.0, with no `NOTICE` file), copied as one path into the Android, shared Compose,
iOS/macOS and web assets. Instagram and its glyph are trademarks of Meta, used only to link to the
app's own Instagram accounts.

The WhatsApp glyph of the contact support screen is the `whatsapp` icon of the same Material Design Icons, copied as
one path into the Android, iOS/macOS, web and Windows apps. WhatsApp and its glyph are trademarks of Meta, used only
to open a conversation with the app's support.

The web's calendar with a pencil (`web/src/components/CalendarEditIcon.tsx`) is drawn in the style of
[Lucide](https://github.com/lucide-icons/lucide)'s `calendar` and `file-pen` icons, with paths adapted
from them (ISC license).

Android draws handwritten notes with [androidx.ink](https://developer.android.com/jetpack/androidx/releases/ink)
(Apache 2.0, with no `NOTICE` file in its artifacts). The pen, marker and eraser icons of its toolbar
(`android/note_drawing/src/main/res/drawable`) are `ink_pen`, `ink_highlighter` and `ink_eraser` of
[Material Symbols](https://github.com/google/material-design-icons) (Apache 2.0, with no `NOTICE` file).

Android plays the books' covers with [Lottie](https://github.com/airbnb/lottie-android) (`lottie-compose`: Apache 2.0, with no
`NOTICE` file in its artifacts). The covers themselves are the project's own drawings, downloaded by the app and never kept here.

The Windows app draws the sparkle of the AI studies and the watch of its "Connect watch" row (`windows/app/Drawings.cs`) with the
`auto_awesome` and `watch` icons of [Material Icons](https://github.com/google/material-design-icons) (Apache 2.0, with no `NOTICE`
file), copied as one path each.

The Windows app plays the animated covers with [Lottie-Windows](https://github.com/CommunityToolkit/Lottie-Windows)
(`CommunityToolkit.WinUI.Lottie`, MIT license, copyright .NET Foundation and Contributors), unmodified, which draws with Microsoft's
[Win2D](https://github.com/microsoft/Win2D) (`Microsoft.Graphics.Win2D`, MIT license, copyright Microsoft Corporation). Of the jars its process runs, [supabase-kt](https://github.com/supabase-community/supabase-kt)
(copyright Jan Tennert) and [FileKit](https://github.com/vinceglb/FileKit) (copyright Vincent Guillebaud) have the MIT license too and no copy of it inside.
The four license texts are in the package, `windows/app/Licenses`: bring them up to date with the libraries.

The store buttons of the web's download page (`web/public/download/index.html`) draw the App Store's mark with
the `apple` icon of [Simple Icons](https://github.com/simple-icons/simple-icons) (CC0 1.0) and Google Play's with the
`logo-google-playstore` icon of [Ionicons](https://github.com/ionic-team/ionicons) (MIT license, copyright Ionic),
in four colors. Apple and its logo are trademarks of Apple Inc., and Google Play and its logo are trademarks of
Google LLC, used only to link to the app's own store listings.

The Wear OS app draws Scripture in [Lora](https://github.com/cyrealtype/Lora-Cyrillic) (`wearApp/src/main/res/font/lora.ttf`),
and the Apple Watch app in the iPhone app's copy of it (`iosApp/iosApp/Fonts/lora.ttf`), unmodified, under the SIL Open Font License 1.1: Copyright 2011 The Lora Project Authors
(https://github.com/cyrealtype/Lora-Cyrillic), with Reserved Font Name "Lora". The font file carries the copyright and a
link to the license in its own metadata.

The Apple Watch app opens the server's WebP pictures with [libwebp](https://chromium.googlesource.com/webm/libwebp) (BSD 3-Clause,
copyright 2010 Google Inc.), unmodified, from the [libwebp-Xcode](https://github.com/SDWebImage/libwebp-Xcode) Swift package. Its license text is in
the app's bundle, `iosApp/watchApp/Licenses/libwebp.txt`.

The iPhone, iPad and Mac app plays the book covers with [lottie-ios](https://github.com/airbnb/lottie-ios) (Apache 2.0, by Airbnb,
with no `NOTICE` file), unmodified, as the framework of the [lottie-spm](https://github.com/airbnb/lottie-spm) Swift package. It has
the code of [ZIPFoundation](https://github.com/weichsel/ZIPFoundation) and [LRUCache](https://github.com/nicklockwood/LRUCache) inside (MIT
license, which asks for its notice in every copy), and of Airbnb's EpoxyCore (Apache 2.0). The license texts are in the app's bundle,
`iosApp/iosApp/Licenses/lottie.txt`: bring them up to date with the package.

The web app plays the covers of the books with [lottie-web](https://github.com/airbnb/lottie-web) (MIT license, copyright 2015
Bodymovin), its light build, unmodified, as a file of its own that the page downloads when the first cover shows. The license text is
served with the site, `web/public/licenses/lottie-web.txt`.
