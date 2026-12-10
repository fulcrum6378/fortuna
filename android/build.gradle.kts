import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "ir.mahdiparastesh.fortuna"
    compileSdk = 37
    buildToolsVersion = System.getenv("ANDROID_BUILD_TOOLS_VERSION")

    defaultConfig {
        applicationId = "ir.mahdiparastesh.fortuna"
        minSdk = 30
        targetSdk = 37
        versionCode = 15
        versionName = "17.1.1"
    }

    flavorDimensions += "calendar"
    productFlavors {
        create("iranian") {
            dimension = "calendar"
            isDefault = true
        }
        create("gregorian") {
            dimension = "calendar"
            applicationIdSuffix = ".gregorian"
        }
    }

    sourceSets.named("main") {
        manifest.srcFile("src/AndroidManifest.xml")
        kotlin.directories += "src/kotlin"
        assets.directories += "../web"
    }
    sourceSets.named("iranian") {
        res.directories += "src/res"
        res.directories += "src/res_iranian"
    }
    sourceSets.named("gregorian") {
        res.directories += "src/res"
        res.directories += "src/res_gregorian"
    }
    sourceSets.named("test") {
        kotlin.directories += "test"
    }

    buildFeatures {
        buildConfig = true
        viewBinding = true
    }
    signingConfigs.create("main") {
        storeFile = file(System.getenv("JKS_PATH"))
        storePassword = System.getenv("JKS_PASS")
        keyAlias = "fortuna"
        keyPassword = System.getenv("JKS_PASS")
    }
    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("main")
        }
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("main")
        }
    }
    lint.checkReleaseBuilds = false

    compileOptions.sourceCompatibility = JavaVersion.VERSION_25
    compileOptions.targetCompatibility = JavaVersion.VERSION_25
    kotlin.target.compilerOptions.jvmTarget.set(JvmTarget.JVM_25)
}

dependencies {
    api(files("lib/iranian-chronology-1.1.jar"))

    implementation(libs.activity.ktx)
    implementation(libs.constraintlayout)
    implementation(libs.core.ktx)
    implementation(libs.drawerlayout)
    implementation(libs.recyclerview)
    implementation(libs.dropbox.android)
    implementation(libs.dropbox.core)
    implementation(libs.material)
    implementation(libs.coroutines.android)
    implementation(libs.nanohttpd)
    testImplementation(libs.junit)
}
