plugins {
    id("com.android.application")
}

android {
    namespace = "io.github.x0wlx.vivorecentsclean"
    compileSdk = 35

    defaultConfig {
        applicationId = "io.github.x0wlx.vivorecentsclean"
        minSdk = 33
        targetSdk = 35
        versionCode = 5
        versionName = "1.0.4"
    }

    signingConfigs {
        create("release") {
            val ksPath = System.getenv("SIGNING_KEYSTORE_PATH")
            if (ksPath != null) {
                storeFile = file(ksPath)
                storePassword = System.getenv("SIGNING_STORE_PASSWORD")
                keyAlias = "vivorecentsclean"
                keyPassword = System.getenv("SIGNING_STORE_PASSWORD")
                storeType = "PKCS12"
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // 使用默认 debug 签名，方便 GitHub Actions 构建后直接安装
            signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        buildConfig = true
    }

    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    packaging {
        resources {
            excludes += setOf(
                "/META-INF/{AL2.0,LGPL2.1}",
                "/META-INF/*.version",
                "/META-INF/CHANGES",
                "/META-INF/README.md",
                "DebugProbesKt.bin"
            )
        }
    }
}

dependencies {
    compileOnly("io.github.libxposed:api:102.0.0")
}
