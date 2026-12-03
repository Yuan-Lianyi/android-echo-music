import java.io.FileInputStream
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.ksp)
}

// 本机密钥与 Jamendo 配置都放 local.properties（不入库），缺失时给出空值/不签名。
val localProperties = Properties().apply {
    val propertiesFile = rootProject.file("local.properties")
    if (propertiesFile.exists()) {
        FileInputStream(propertiesFile).use { input -> load(input) }
    }
}

val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        keystorePropertiesFile.inputStream().use { load(it) }
    }
}
val hasReleaseSigning = keystorePropertiesFile.exists() &&
    keystoreProperties.getProperty("storeFile") != null

android {
    namespace = "com.example.android_echo_music"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.android_echo_music"
        minSdk = 24
        targetSdk = 37
        // W4 收尾版本：对外演示与答辩使用 1.0.0
        versionCode = 2
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        val jamendoClientId = localProperties.getProperty("JAMENDO_CLIENT_ID").orEmpty()
        buildConfigField("String", "JAMENDO_CLIENT_ID", "\"$jamendoClientId\"")
    }

    buildFeatures {
        viewBinding = true
        // AGP 9 默认关闭 BuildConfig，设置页要读版本号
        buildConfig = true
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            // R8 代码压缩 + 资源优化；keep 规则见 app/src/main/keepRules/rules.keep
            optimization {
                enable = true
            }
            signingConfig = if (hasReleaseSigning) signingConfigs.getByName("release") else null
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.fragment.ktx)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.recyclerview)

    // 生命周期与协程：ViewModel + StateFlow 订阅
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.kotlinx.coroutines.android)

    // 单 Activity + 多 Fragment 导航
    implementation(libs.androidx.navigation.fragment.ktx)
    implementation(libs.androidx.navigation.ui.ktx)

    // 播放内核：后台播放 + 通知栏（MediaSessionService）
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.session)

    // 封面加载与缓存
    implementation(libs.coil)

    // 网络请求与 JSON 解析（对齐课程实验 8 技术栈：Retrofit + Gson）
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp)
    implementation(libs.gson)

    // 本地结构化数据：授权文件夹、歌单、收藏、播放历史（音频文件不入库）
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}