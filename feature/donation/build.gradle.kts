import com.codingfeline.buildkonfig.compiler.FieldSpec
import java.util.Properties

plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
    alias(libs.plugins.bibleplanner.kotlin.composeMultiplatform)
    alias(libs.plugins.buildkonfig)
}

kotlin {
    android {
        namespace = "com.quare.bibleplanner.feature.donation"
        withHostTest {}
    }

    jvm()

    sourceSets {
        commonMain.dependencies {
            // Core
            implementation(projects.core.model)
            api(projects.core.presentation)
            implementation(projects.core.provider.language)
            implementation(projects.core.provider.analytics)
            implementation(projects.core.utils)

            // UI
            implementation(projects.ui.component)
            implementation(projects.ui.utils)

            // Navigation 3
            implementation(libs.navigation3.ui)
            implementation(libs.androidx.lifecycle.viewmodelCompose)

            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)

            // Compose
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.materialIconsExtended)
            implementation(libs.compose.components.resources)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

buildkonfig {
    packageName = "com.quare.bibleplanner.feature.donation.generated"
    objectName = "DonationBuildKonfig"

    defaultConfigs {
        val properties = Properties()
        val localPropertiesFile = rootProject.file("local.properties")
        if (localPropertiesFile.exists()) {
            properties.load(localPropertiesFile.inputStream())
        }

        buildConfigField(
            type = FieldSpec.Type.STRING,
            name = "BTC_ONCHAIN",
            value = properties.getProperty("BTC_ONCHAIN").orEmpty(),
        )
        buildConfigField(
            type = FieldSpec.Type.STRING,
            name = "BTC_LIGHTNING",
            value = properties.getProperty("BTC_LIGHTNING").orEmpty(),
        )
        buildConfigField(
            type = FieldSpec.Type.STRING,
            name = "USDT_ERC20",
            value = properties.getProperty("USDT_ERC20").orEmpty(),
        )
        buildConfigField(
            type = FieldSpec.Type.STRING,
            name = "USDT_TRC20",
            value = properties.getProperty("USDT_TRC20").orEmpty(),
        )
        buildConfigField(
            type = FieldSpec.Type.STRING,
            name = "PIX_KEY",
            value = properties.getProperty("PIX_KEY").orEmpty(),
        )
    }
}
