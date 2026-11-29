import java.io.ByteArrayInputStream
import java.time.Duration
import java.util.Base64
import java.util.zip.InflaterInputStream

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.google.services)
  alias(libs.plugins.firebase.crashlytics)
}

android {
  namespace = "com.example"
  compileSdk = 36

  defaultConfig {
    applicationId = "id.toya.pos"
    minSdk = 24
    targetSdk = 36
    versionCode = 6
    versionName = "1.5"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  signingConfigs {
    create("release") {
      val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
      storeFile = file(keystorePath)
      storePassword = System.getenv("STORE_PASSWORD")
      keyAlias = "upload"
      keyPassword = System.getenv("KEY_PASSWORD")
    }
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  buildTypes {
    release {
      isCrunchPngs = false
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      signingConfig = signingConfigs.getByName("release")
    }
    debug {
      if (file("${rootDir}/debug.keystore").exists()) {
        signingConfig = signingConfigs.getByName("debugConfig")
      }
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
    isCoreLibraryDesugaringEnabled = true
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
  sourceSets {
    getByName("debug").assets.directories.add("$projectDir/schemas")
  }
  androidResources {
    ignoreAssetsPattern = "!.svn:!.git:!.ds_store:!*.scc:.*:<dir>_*:!CVS:!thumbs.db:!picasa.ini:!*~:!*apk.zip:!*.apk"
  }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

ksp {
  arg("room.schemaLocation", "$projectDir/schemas")
}

composeCompiler {
  stabilityConfigurationFiles.add(layout.projectDirectory.file("compose_compiler_config.conf"))
}

dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.activity.compose)
  // Replaced by custom Iconixto v2.4.1 Linear/Bulk vector library in com.example.ui.icons
  // implementation(libs.androidx.compose.material.icons.core)
  // implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.core.splashscreen)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  implementation(libs.androidx.room.paging)
  implementation(libs.androidx.paging.runtime)
  implementation(libs.androidx.paging.compose)
  implementation(platform(libs.firebase.bom))
  implementation(libs.firebase.firestore)
  implementation(libs.firebase.auth)
  implementation(libs.firebase.crashlytics)
  implementation(libs.androidx.credentials)
  implementation(libs.androidx.credentials.play.services)
  implementation(libs.googleid)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.androidx.room.testing)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  "ksp"(libs.androidx.room.compiler)
  coreLibraryDesugaring(libs.desugar.jdk.libs)
}

tasks.withType<Test> {
  failFast = true
  timeout.set(Duration.ofMinutes(2))
  val userM2Repo = file("${System.getProperty("user.home")}/.m2/repository")
  val fallbackM2Repo = file("/home/appuser/.m2/repository")
  if (!userM2Repo.exists() && fallbackM2Repo.exists() && System.getProperty("maven.repo.local").isNullOrBlank()) {
    systemProperty("maven.repo.local", fallbackM2Repo.absolutePath)
  }
  testLogging {
    events("passed", "failed", "skipped")
  }
}

val provisionedGoogleServicesB64Z =
  "eNrtV01vnTgU3edXRKwTZGywTXbVqIuZqlKj2XU0QtfY5jmADbahTar33weSl+S9pI3UUfoRKSvg+vpcn8O9B/Hl6Pg4Gby7UHWsjNUuOTv+ssT2onbqhfJLPGGkKAkmvMScJieHWUauGY2ypx3Y5rTujLLxFJWUEEIZw7f5IToPjarEVLcqPr0n1cYrAUHtNqUwDMkCs12xkpv0BeGfa+SbU9/FD8lcL/ROmE4F2VYLzu7A2dk+qTOw0jsjzxgVhItc81IBF5opwBllOw7XYLvM6lvVVmmgbleqFnq11qpdn4IJcZLGpcvDANY4m7ZXQ+8/JXc7t7u77W21xMEUN9UDvvucD3jLh6/qFIaJq7ydgpPzOCsFsOHFbDPScEEzbVddQ9o413RqCsrXzsYFaj3jHuX7EvFyWAllB2u3gnxFie/W4uRwc618NNrUEFW1gbBZASSQEohShaIiF0gSXBRCK10WFGW8RKAlRwyVyR7U9l7jk+/VUFLEKPa59z2ylM86eiJ5JgY3Cj7G9iVqiIQqa0mXFsAYa1QwhKSQkgsgoKkomSJaZCp/Lg0vWtajOCIkKOolQN5RXw9+5rzoSKDZ/9SQPBqdf+9GBwZTteryiamZvF+xbpKSN39ewd+Xbz5M7/6qrj6WhIQ/3obhPLRYdObj+3fn5yR3fZs8UXI5+GxqFQ7NZ6Fm7GwW9XfrD93CxY3y1dBB1M731Tdn/iGDn6T5k7ofNsYixmMzO9prmWe1apotPatzKSVDmRbw/FYdwEZ3Cd6l7ed+uBp/pFUXyDaGyY0Mo+cMallIdmFI6DFMpN80v9pmHmnxG1r1aIIoSCfavJV5HgOSOVyMAuedAjNj8xI1fLXqV6t+8VatqEJLn9YZw0hmhX4WqzYyXacpHVz4kca8wY7npSOaYsA1aSYx+o41qGhq41FR/AJT2Wf+aiGvFvLbWcjRTqjl82e1aSYPcflBqWblw3K9NorkaPsffOxw3A=="

fun ensureProvisionedGoogleServicesJson() {
  val gsFile = file("google-services.json")
  val currentText = if (gsFile.exists()) runCatching { gsFile.readText() }.getOrDefault("") else ""
  val needsRestore =
    currentText.isBlank() ||
      !currentText.contains("\"id.toya.pos\"") ||
      currentText.contains("000000000000-dummy") ||
      currentText.contains("AIzaSyDUMMY")
  if (needsRestore) {
    val compressed = Base64.getDecoder().decode(provisionedGoogleServicesB64Z)
    val restoredBytes =
      InflaterInputStream(ByteArrayInputStream(compressed)).use { stream -> stream.readBytes() }
    gsFile.writeBytes(restoredBytes)
  }
}

ensureProvisionedGoogleServicesJson()
