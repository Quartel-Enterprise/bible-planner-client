## Stack

- **Kotlin Multiplatform (KMP)** targeting Android, iOS, macOS and the web, plus the JVM for tests and tools, and watchOS
  for the core modules [the Apple Watch app](watchos-app.md) uses
- **Jetpack Compose** (Android), **SwiftUI** (iOS and macOS) and **React** (web) for the native UIs
- **Koin** for dependency injection
- **Room** (KMP) for local database
- **DataStore Preferences** for user preferences
- **kotlinx.serialization** for JSON
- **kotlinx.coroutines** for async
- **Navigation 3** with type-safe routes
- **React web app** (`web/`, in progress): Vite, React, TypeScript, Tailwind and shadcn/ui over the `shared` JS
  library, see [native UI migration](native-ui-migration.md#the-react-web-app)
