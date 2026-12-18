# 땡처리 레이더 (TtangRadar) R8/ProGuard 규칙
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Google Mobile Ads SDK (AdMob) — SDK 내장 consumer rules 를 보완
-keep class com.google.android.gms.ads.** { *; }
-keep class com.google.android.gms.common.** { *; }
-dontwarn com.google.android.gms.**

# Chrome Custom Tabs
-keep class androidx.browser.** { *; }

# WorkManager — 리포팅 워커(리플렉션으로 생성됨)
-keep class com.monogrid.ttangradar.notify.DealCheckWorker { *; }
-keep class * extends androidx.work.ListenableWorker { *; }
-dontwarn com.google.common.**
