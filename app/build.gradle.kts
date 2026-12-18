import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

// ─────────────────────────────────────────────────────────────────────────────
// 배포용 설정값 로드
//   우선순위: 환경변수 > Gradle -P 프로퍼티 > local.properties > 기본값(Google 테스트 ID)
//
//   · AdMob 배포 ID 교체 위치 (local.properties 예시는 local.properties.example 참고)
//       ADMOB_APP_ID=ca-app-pub-################~##########
//       ADMOB_BANNER_ID=ca-app-pub-################/##########
//       ADMOB_INTERSTITIAL_ID=ca-app-pub-################/##########
//   · 딜 피드 주소 교체 위치
//       FEED_URL=https://databizexpert.github.io/ttang-radar/deals.json
// ─────────────────────────────────────────────────────────────────────────────
val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

fun configValue(key: String): String? =
    System.getenv(key)?.takeIf { it.isNotBlank() }
        ?: (project.findProperty(key) as String?)?.takeIf { it.isNotBlank() }
        ?: localProps.getProperty(key)?.takeIf { it.isNotBlank() }

// Google AdMob 공식 테스트 광고 ID — 배포 전 반드시 위 방법으로 교체할 것
val admobAppId = configValue("ADMOB_APP_ID") ?: "ca-app-pub-3940256099942544~3347511713"
val admobBannerId = configValue("ADMOB_BANNER_ID") ?: "ca-app-pub-3940256099942544/6300978111"
val admobInterstitialId = configValue("ADMOB_INTERSTITIAL_ID") ?: "ca-app-pub-3940256099942544/1033173712"
val feedUrl = configValue("FEED_URL") ?: "https://databizexpert.github.io/ttang-radar/deals.json"
val interstitialFrequency = configValue("INTERSTITIAL_FREQUENCY")?.toIntOrNull() ?: 3

// ─────────────────────────────────────────────────────────────────────────────
// 릴리스 서명 키 로드
//   keystore.properties (프로젝트 루트) 또는 GitHub Actions Secrets(환경변수) 사용.
//   keystore.properties 예시는 keystore.properties.example 참고.
//   키가 없으면 debug 키로 서명해 빌드 자체는 항상 성공하도록 한다.
//   (스토어 업로드용 .aab 는 반드시 업로드 키로 서명해야 한다.)
// ─────────────────────────────────────────────────────────────────────────────
val keystoreProps = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

fun signingValue(key: String, envKey: String): String? =
    keystoreProps.getProperty(key)?.takeIf { it.isNotBlank() }
        ?: System.getenv(envKey)?.takeIf { it.isNotBlank() }

val storeFilePath = signingValue("storeFile", "KEYSTORE_PATH")
val storePasswordValue = signingValue("storePassword", "KEYSTORE_PASSWORD")
val keyAliasValue = signingValue("keyAlias", "KEY_ALIAS")
val keyPasswordValue = signingValue("keyPassword", "KEY_PASSWORD")

val hasReleaseKeystore = storeFilePath != null &&
    rootProject.file(storeFilePath).exists() &&
    storePasswordValue != null && keyAliasValue != null && keyPasswordValue != null

android {
    namespace = "com.monogrid.ttangradar"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.monogrid.ttangradar"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"

        // AdMob 앱 ID → AndroidManifest 의 ${admobAppId} 플레이스홀더로 주입
        manifestPlaceholders["admobAppId"] = admobAppId

        // AdMob 광고 단위 ID · 피드 URL → BuildConfig 로 주입
        buildConfigField("String", "ADMOB_BANNER_ID", "\"$admobBannerId\"")
        buildConfigField("String", "ADMOB_INTERSTITIAL_ID", "\"$admobInterstitialId\"")
        buildConfigField("String", "FEED_URL", "\"$feedUrl\"")
        buildConfigField("int", "INTERSTITIAL_FREQUENCY", interstitialFrequency.toString())

        vectorDrawables {
            useSupportLibrary = true
        }
    }

    signingConfigs {
        if (hasReleaseKeystore) {
            create("release") {
                storeFile = rootProject.file(storeFilePath!!)
                storePassword = storePasswordValue
                keyAlias = keyAliasValue
                keyPassword = keyPasswordValue
                enableV1Signing = true
                enableV2Signing = true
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
            signingConfig = if (hasReleaseKeystore) {
                signingConfigs.getByName("release")
            } else {
                // 업로드 키 미설정 시: 서명된 .aab 를 만들기 위한 fallback (Play 업로드 불가)
                signingConfigs.getByName("debug")
            }
        }
        debug {
            isMinifyEnabled = false
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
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
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.core)

    // Google AdMob (배너 + 전면 광고)
    implementation(libs.play.services.ads)

    // Chrome Custom Tabs (외부 딜 링크 열기)
    implementation(libs.androidx.browser)

    // WorkManager — 주기적 새 딜 확인 + 로컬 알림
    implementation(libs.androidx.work.runtime.ktx)

    implementation(libs.kotlinx.coroutines.android)

    debugImplementation(libs.androidx.ui.tooling)
}
