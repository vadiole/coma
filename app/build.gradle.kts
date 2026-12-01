plugins {
    id("com.android.application")
}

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

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
        }
        release {
            optimization {
                enable = true
            }
            vcsInfo.include = false
            signingConfig = signingConfigs.getByName("debug")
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
