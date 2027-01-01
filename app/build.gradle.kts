import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val signingProps = Properties().apply {
    val f = file("/workspace/nabd-signing.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    namespace = "com.qafost.nabd"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.qafost.nabd"
        minSdk = 24
        targetSdk = 34
        versionCode = 233
        versionName = "1.11.29"
    }

    signingConfigs {
        create("release") {
            if (signingProps.isNotEmpty()) {
                storeFile = file(signingProps.getProperty("storeFile"))
                storePassword = signingProps.getProperty("storePassword")
                keyAlias = signingProps.getProperty("keyAlias")
                keyPassword = signingProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = if (signingProps.isNotEmpty()) signingConfigs.getByName("release") else signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true
        buildConfig = true
    }
    composeOptions { kotlinCompilerExtensionVersion = "1.5.14" }
    packaging { resources.excludes += setOf("/META-INF/{AL2.0,LGPL2.1}") }
    testOptions {
        unitTests.isReturnDefaultValues = true
        unitTests.isIncludeAndroidResources = true
        unitTests.all { it.filter { excludeTestsMatching("*Nothing4*") } }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.2")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.2")
    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("com.airbnb.android:lottie-compose:6.4.0")
    implementation("androidx.media3:media3-exoplayer:1.3.1")
    implementation("dev.chrisbanes.haze:haze:1.0.0")
    implementation("androidx.media3:media3-session:1.3.1")
    implementation("androidx.media3:media3-ui:1.3.1")
    implementation("androidx.work:work-runtime-ktx:2.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.12.2")
    testImplementation("androidx.test:core:1.5.0")
    testImplementation(platform("androidx.compose:compose-bom:2024.06.00"))
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation(platform("androidx.compose:compose-bom:2024.06.00"))
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    testImplementation("org.json:json:20240303")
}

/**
 * حارس مدخل التطبيق: البيلد بيقف لو الـmanifest المدموج مفيهوش أي component بـMAIN + LAUNCHER
 * مفعّل. الباج ده حصل فعلاً (التطبيق اتثبت من غير أي أيقونة في الشاشة) فمينفعش يعدي تاني.
 */
val verifyLauncherEntry by tasks.registering {
    dependsOn("processReleaseMainManifest")
    doLast {
        val root = layout.buildDirectory.dir("intermediates").get().asFile
        val manifests = root.walkTopDown()
            .filter { it.isFile && it.name == "AndroidManifest.xml" && it.path.contains("merged_manifest") }
            .toList()
        if (manifests.isEmpty()) throw GradleException("verifyLauncherEntry: مفيش merged manifest — مش قادر أتحقق.")
        val text = manifests.maxByOrNull { it.lastModified() }!!.readText()
        val hasMain = text.contains("android.intent.action.MAIN")
        val hasLauncher = text.contains("android.intent.category.LAUNCHER")
        if (!hasMain || !hasLauncher) {
            throw GradleException("verifyLauncherEntry: مفيش MAIN/LAUNCHER في المانيفست المدموج — التطبيق هيتثبت من غير أيقونة.")
        }
        // لازم يبقى فيه component واحد على الأقل مش متعطّل بيحمل الفلتر ده
        val enabledLauncher = Regex(
            """<(activity|activity-alias)[^>]*?android:enabled="true"[^>]*?>[\s\S]{0,800}?android.intent.category.LAUNCHER""",
        ).containsMatchIn(text) || Regex(
            """<(activity|activity-alias)(?:(?!android:enabled="false")[^>])*?>[\s\S]{0,800}?android.intent.category.LAUNCHER""",
        ).containsMatchIn(text)
        if (!enabledLauncher) {
            throw GradleException("verifyLauncherEntry: كل مداخل التطبيق متعطّلة — مفيش أيقونة هتظهر على الشاشة.")
        }
    }
}

tasks.matching { it.name == "assembleRelease" || it.name == "assembleDebug" }.configureEach {
    dependsOn(verifyLauncherEntry)
}
