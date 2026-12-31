rootProject.name = "BiblePlanner"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
        // Why: Maven Central sometimes answers 404 for artifacts it serves; Google's mirror of it is the fallback.
        maven("https://maven-central.storage-download.googleapis.com/maven2/") { name = "MavenCentralMirror" }
    }
}

dependencyResolutionManagement {
    repositories {
        // Why: these filters don't keep Renovate from asking the other repositories for Google's groups: the package
        // rule of renovate.json that names dl.google.com does, and lists fewer groups on purpose (see its description).
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        // Why: Maven Central sometimes answers 404 for artifacts it serves; Google's mirror of it is the fallback.
        maven("https://maven-central.storage-download.googleapis.com/maven2/") { name = "MavenCentralMirror" }
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

include(":androidApp")
include(":wearApp")
include(":watchShared")
include(":shared")
include(":shared:testing")
include(":core:model")
include(":core:books")
include(":core:books:testing")
include(":core:search")
include(":core:plan")
include(":core:plan:testing")
include(":core:watch")
include(":core:clear")
include(":core:clear:impl")
include(":core:sync")
include(":core:sync:testing")
include(":core:utils")
include(":core:presentation")
include(":core:presentation:testing")
include(":core:user")
include(":core:date")
include(":core:devices")
include(":core:watch_link")
include(":core:dev_sign_in")
include(":core:ai_content_report")
include(":core:pro_status")
include(":core:background_work")
include(":core:install_attribution")
include(":core:profile")
include(":core:image")
include(":core:verse_annotations")
include(":core:provider:koin")
include(":core:provider:platform")
include(":core:mobile_app")
include(":core:provider:room")
include(":core:provider:room:testing")
include(":core:provider:data_store")
include(":core:provider:data_store:testing")
include(":core:provider:supabase")
include(":core:provider:supabase:testing")
include(":core:provider:analytics")
include(":core:provider:app_check")
include(":core:provider:crashlytics")
include(":core:provider:ads")
include(":core:provider:ads:testing")
include(":core:preferences:material_you")
include(":core:preferences:material_you:testing")
include(":core:preferences:theme_selection")
include(":core:preferences:theme_selection:testing")
include(":core:preferences:study_suggestion")
include(":core:reading_reminder")
include(":core:in_app_update")
include(":core:day_study")
include(":core:day_study:testing")
include(":core:chapter_study")
include(":core:chapter_study:testing")
include(":core:study_unlock")
include(":core:chapter_listening")
include(":core:chapter_listening:testing")
include(":core:episodes")
include(":core:episodes:testing")
include(":core:legal")
include(":core:covers")
include(":feature:reading_plan")
include(":feature:day")
include(":feature:day_study")
include(":feature:chapter_study")
include(":feature:day_reading_complete")
include(":feature:study_unlock")
include(":feature:chat")
include(":feature:preferences:theme_selection")
include(":feature:preferences:study_suggestion")
include(":feature:preferences:reading_reminder")
include(":feature:material_you")
include(":feature:delete_progress")
include(":feature:delete_account")
include(":feature:connect_watch")
include(":feature:tester_tools")
include(":feature:delete_version")
include(":feature:delete_notes")
include(":feature:logout")
include(":feature:add_notes_free_warning")
include(":feature:preferences:edit_plan_start_date")
include(":feature:login")
include(":feature:login_warning")
include(":feature:login_sync_nudge")
include(":core:login_nudge")
include(":core:review")
include(":feature:preferences:bible_version")
include(":feature:preferences:app_language")
include(":feature:read")
include(":feature:verse:share")
include(":feature:verse:add_note")
include(":feature:verse:selection_menu")
include(":feature:verse:annotations")
include(":android:designsystem")
include(":android:navigation")
include(":android:note_drawing")
include(":android:screenshots:testing")
// Why: every native screen is its own module under android/feature, found here so that adding one edits no shared file.
file("android/feature")
    .listFiles { dir -> dir.resolve("build.gradle.kts").isFile }
    .orEmpty()
    .sortedBy { dir -> dir.name }
    .forEach { dir -> include(":android:feature:${dir.name}") }

include(":feature:paywall")
include(":feature:paywall_teaser")
include(":feature:congrats")
include(":feature:sync_status")
include(":feature:subscription_details")
include(":feature:account_details")
include(":feature:edit_profile")
include(":core:provider:billing")
include(":core:provider:language")
include(":core:provider:measurement_protocol")
include(":core:remote_config")
include(":feature:contact_support")
include(":feature:report_ai_content")
include(":feature:profile")
include(":feature:main")
include(":feature:books")
include(":feature:book_details")
include(":feature:episodes")
include(":feature:release_notes")
include(":feature:legal")
include(":feature:donation")
include(":feature:donation:pix_qr")
include(":feature:mobile_app")
include(":core:utils:json_reader")
include(":core:network")
include(":core:notification")
include(":feature:notification_permission")
include(":feature:in_app_update")
include(":tools:baseline-profile")
include(":tools:agent-cli")
include(":windows:bridge")
include(":webBridge")
