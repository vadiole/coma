import java.util.Properties

plugins {
    id("com.android.application")
}

val uploadKey = file(System.getenv("COMA_KEYSTORE_PROPERTIES") ?: "${System.getProperty("user.home")}/Documents/projects-metadata/coma/keystore/keystore.properties")
    .takeIf { it.exists() }
    ?.let { Properties().apply { it.inputStream().use(::load) } }

android {
    namespace = "vadiole.coma"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "vadiole.coma"
        minSdk = 31
        targetSdk = 37
        versionCode = 1
        versionName = "1.0.0"
        base.archivesName = "coma-v$versionName"
    }

    androidResources {
        generateLocaleConfig = false
        localeFilters += listOf("en")
    }

    signingConfigs {
        if (uploadKey != null) {
            create("upload") {
                storeFile = file(uploadKey.getProperty("storeFile"))
                storePassword = uploadKey.getProperty("storePassword")
                keyAlias = uploadKey.getProperty("keyAlias")
                keyPassword = uploadKey.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
        }
        release {
            optimization {
                enable = true
            }
            vcsInfo.include = false
            signingConfig = signingConfigs.findByName("upload") ?: signingConfigs.getByName("debug")
        }
        create("alpha") {
            initWith(getByName("release"))
            applicationIdSuffix = ".alpha"
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    sourceSets {
        getByName("alpha") {
            kotlin.directories.add("src/release/kotlin")
        }
    }

    packaging {
        resources {
            excludes += "kotlin/**"
            excludes += "META-INF/**"
            excludes += "DebugProbesKt.bin"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        buildConfig = true
    }

    lint {
        abortOnError = true
        warningsAsErrors = true
        disable += listOf(
            "StaticFieldLeak",
            "GradleDependency",
            "NewerVersionAvailable",
            "AndroidGradlePluginVersion",
            "OldTargetApi",
            "ViewConstructor",
        )
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}
