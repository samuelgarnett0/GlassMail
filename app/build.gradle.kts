plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp") version "2.0.21-1.0.25"
}

android {
    namespace = "com.leumas.glassmail"
    compileSdk = 35

    sourceSets {
        getByName("main") {
            java.srcDirs("src/main/java")
            res.srcDirs("src/main/res", "src/res")
        }
    }

    defaultConfig {
        applicationId = "com.leumas.glassmail"
        minSdk = 28
        targetSdk = 35
        versionCode = 10
        versionName = "0.7.0-alpha"

        vectorDrawables {
            useSupportLibrary = true
        }
    }

    // CI signs every build with one fixed key (GitHub secret GLASSMAIL_KEYSTORE_B64) so that in-app
    // updates can install over the previous version. Local builds keep the normal debug key.
    val updateKeystore = System.getenv("GLASSMAIL_KEYSTORE")?.let { file(it) }?.takeIf { it.exists() }
    signingConfigs {
        if (updateKeystore != null) {
            create("updates") {
                storeFile = updateKeystore
                storeType = "pkcs12"
                storePassword = System.getenv("GLASSMAIL_KEYSTORE_PASSWORD") ?: "glassmail"
                keyAlias = "glassmail"
                keyPassword = System.getenv("GLASSMAIL_KEYSTORE_PASSWORD") ?: "glassmail"
            }
        }
    }

    buildTypes {
        debug {
            if (updateKeystore != null) signingConfig = signingConfigs.getByName("updates")
        }
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "META-INF/NOTICE.md"
            excludes += "META-INF/LICENSE.md"
            excludes += "META-INF/LICENSE.txt"
            excludes += "META-INF/NOTICE.txt"
            excludes += "META-INF/DEPENDENCIES"
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.09.03")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.6")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    // Real IMAP / SMTP Mail Engine (Gmail App Password, Outlook, iCloud, Custom IMAP)
    implementation("org.eclipse.angus:jakarta.mail:2.0.3")

    // Local Offline SQLite Cache (Room)
    val roomVersion = "2.6.1"
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    ksp("androidx.room:room-compiler:$roomVersion")

    // HTML Email & Image Extraction + Async Image Rendering
    implementation("org.jsoup:jsoup:1.18.1")
    implementation("io.coil-kt:coil-compose:2.7.0")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
