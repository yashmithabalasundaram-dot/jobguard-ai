import java.net.Inet4Address
import java.net.NetworkInterface

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

fun detectHostLanIp(): String {
    return try {
        val virtualKeywords = listOf("vmware", "vmnet", "virtual", "vbox", "hyper-v", "vethernet", "docker", "wsl", "loopback", "tunnel")
        val interfaces = NetworkInterface.getNetworkInterfaces()?.toList() ?: emptyList()
        val candidates = interfaces
            .filter { iface ->
                val label = "${iface.name} ${iface.displayName}".lowercase()
                iface.isUp && !iface.isLoopback && !iface.isVirtual && virtualKeywords.none { label.contains(it) }
            }
            .flatMap { it.inetAddresses.toList() }
            .filterIsInstance<Inet4Address>()
            .map { it.hostAddress }
            .filter { ip ->
                ip.startsWith("192.168.") || ip.startsWith("172.") || ip.startsWith("10.")
            }
        candidates.firstOrNull { !it.startsWith("172.17.") } ?: candidates.firstOrNull() ?: "172.23.54.137"
    } catch (_: Exception) {
        "172.23.54.137"
    }
}

val hostLanIp = detectHostLanIp()
val prodApiUrl = (project.findProperty("PROD_API_URL") as? String)?.trim()?.takeIf { it.isNotEmpty() }
    ?: "https://api.jobguardai.com/jobguard_ai/backend/api/"

val releaseStorePath = (project.findProperty("JOBGUARD_STORE_FILE") as? String) ?: System.getenv("JOBGUARD_STORE_FILE")
val releaseStoreFile = releaseStorePath?.takeIf { it.isNotBlank() }?.let { file(it) }?.takeIf { it.exists() }
val isReleaseBuildRequested = gradle.startParameter.taskNames.any { it.contains("Release", ignoreCase = true) }
if (isReleaseBuildRequested) {
    val lowerProd = prodApiUrl.lowercase()
    require(lowerProd.startsWith("https://")) {
        "Release build requires an HTTPS PROD_API_URL, got: $prodApiUrl"
    }
    val forbiddenHosts = listOf("localhost", "127.0.0.1", "10.0.2.2", "192.168.", "172.16.", "172.23.")
    require(forbiddenHosts.none { lowerProd.contains(it) }) {
        "Release build PROD_API_URL must not point to a local/private address: $prodApiUrl"
    }
}

android {
    namespace = "com.jobguardai.jobguardai"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.jobguardai.jobguardai"
        minSdk = 24
        targetSdk = 35
        versionCode = 3
        versionName = "1.2.0"

        buildConfigField("String", "LOCAL_SERVER_IP", "\"$hostLanIp\"")
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (releaseStoreFile != null) {
            create("release") {
                storeFile = releaseStoreFile
                storePassword = (project.findProperty("JOBGUARD_STORE_PASSWORD") as? String) ?: System.getenv("JOBGUARD_STORE_PASSWORD") ?: ""
                keyAlias = (project.findProperty("JOBGUARD_KEY_ALIAS") as? String) ?: System.getenv("JOBGUARD_KEY_ALIAS") ?: ""
                keyPassword = (project.findProperty("JOBGUARD_KEY_PASSWORD") as? String) ?: System.getenv("JOBGUARD_KEY_PASSWORD") ?: ""
            }
        }
    }

    buildTypes {
        debug {
            manifestPlaceholders["usesCleartextTraffic"] = "true"
            buildConfigField("String", "API_BASE_URL", "\"http://$hostLanIp/jobguard_ai/backend/api/\"")
            buildConfigField("Boolean", "IS_PRODUCTION", "false")
        }
        release {
            isMinifyEnabled = false
            if (releaseStoreFile != null) {
                signingConfig = signingConfigs.getByName("release")
            }
            manifestPlaceholders["usesCleartextTraffic"] = "false"
            buildConfigField("String", "API_BASE_URL", "\"$prodApiUrl\"")
            buildConfigField("Boolean", "IS_PRODUCTION", "true")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)

    // Google Play In-App Auto-Updates
    implementation("com.google.android.play:app-update-ktx:2.1.0")

    // Room
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    annotationProcessor(libs.androidx.room.compiler)

    // Network & JSON
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.gson)
    implementation(libs.androidx.browser)

    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
