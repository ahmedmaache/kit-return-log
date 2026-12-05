plugins {
    id("com.android.application")
}

fun releaseValue(name: String) = providers.environmentVariable(name).orNull.orEmpty()

fun androidString(value: String): String {
    val escaped = value.replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\r", "\\r")
        .replace("\n", "\\n")
    return "\"$escaped\""
}

val uploadKeystore = releaseValue("KIT_UPLOAD_KEYSTORE")
val uploadAlias = releaseValue("KIT_UPLOAD_KEY_ALIAS")
val uploadStorePassword = releaseValue("KIT_UPLOAD_STORE_PASSWORD")
val uploadKeyPassword = releaseValue("KIT_UPLOAD_KEY_PASSWORD")
val signingValues = listOf(uploadKeystore, uploadAlias, uploadStorePassword, uploadKeyPassword)
val signRelease = signingValues.all { it.isNotBlank() }
require(signRelease || signingValues.all { it.isBlank() }) { "Configure all upload key values for signing." }

android {
    namespace = "com.kitreturnlog.app"
    compileSdk = 36

    defaultConfig {
        applicationId = releaseValue("KIT_APPLICATION_ID").ifBlank { "com.kitreturnlog.app" }
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
        resValue("string", "release_publisher_name", androidString(releaseValue("KIT_PUBLISHER_NAME")))
        resValue("string", "release_privacy_url", androidString(releaseValue("KIT_PRIVACY_URL")))
        resValue("string", "release_support_email", androidString(releaseValue("KIT_SUPPORT_EMAIL")))
    }

    buildFeatures {
        resValues = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    signingConfigs {
        if (signRelease) {
            create("upload") {
                storeFile = file(uploadKeystore)
                storePassword = uploadStorePassword
                keyAlias = uploadAlias
                keyPassword = uploadKeyPassword
            }
        }
    }

    buildTypes {
        release {
            if (signRelease) signingConfig = signingConfigs.getByName("upload")
        }
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}
