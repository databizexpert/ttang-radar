# 📱 땡처리 레이더 (TtangRadar) — Android 앱 · Google Play 패키지

> 「땡처리 레이더」 Android 앱 + Google AdMob 광고 수익 구조 + Google Play 스토어 등록용 패키지 일체
> 패키지명: `com.monogrid.ttangradar` · 버전: 1.0.0 (versionCode 1) · minSdk 24 / targetSdk 35 · Kotlin 2.0.21 + Jetpack Compose(Material 3)

---

## 1. 빠른 시작 (3단계)

1. 이 폴더(`02_App_TtangRadar`)의 내용을 **GitHub 저장소 `databizexpert/ttang-radar` 루트**로 push
   → `.github/workflows/build-aab.yml` 이 자동 실행되어 **`.aab` + `.apk` 아티팩트**가 생성됩니다.
2. 저장소 **Settings → Pages** 에서 Source 를 **`Deploy from a branch` → `main` / `/docs`** 로 설정
   → 아래 URL 이 공개됩니다.
   - 피드: `https://databizexpert.github.io/ttang-radar/deals.json`
   - 개인정보처리방침: `https://databizexpert.github.io/ttang-radar/privacy-policy.html`
   - app-ads.txt: `https://databizexpert.github.io/ttang-radar/app-ads.txt`
   - 랜딩: `https://databizexpert.github.io/ttang-radar/`
3. 배포 전 `store-listing/app-ads.txt`(docs 사본 포함)의 `pub-0000000000000000` 과 AdMob 배포용 ID 를 실제 값으로 교체
   (아래 4. 배포용 값 교체 참고) → 상세 절차는 [`RELEASE_CHECKLIST.md`](RELEASE_CHECKLIST.md)

> GitHub Actions Secrets(키스토어·AdMob ID)를 등록하지 않아도 빌드는 성공합니다.
> 이 경우 **debug 키로 서명 + Google 공식 테스트 광고 ID** 로 빌드되므로 Play 업로드 전 반드시 교체하세요.

---

## 2. 폴더 구조

```
02_App_TtangRadar/
├─ .github/workflows/build-aab.yml        # GitHub Actions: JDK 17 + Android SDK 35 → bundleRelease/assembleRelease → 아티팩트
├─ settings.gradle.kts / build.gradle.kts # Gradle 8.9 · AGP 8.7.3 · Kotlin 2.0.21
├─ gradle/libs.versions.toml              # 버전 카탈로그 (Compose BOM 2024.10.01, play-services-ads 23.5.0, WorkManager 2.9.1 …)
├─ gradle/wrapper/ (gradle-wrapper.jar + properties)
├─ gradlew / gradlew.bat
├─ gradle.properties
├─ local.properties.example               # ★ AdMob ID · FEED_URL 교체 위치 (복사해서 local.properties 로)
├─ keystore.properties.example            # ★ 릴리스 업로드 키 설정 위치 (복사해서 keystore.properties 로)
├─ .gitignore
├─ RELEASE_CHECKLIST.md                   # 빌드 · 출시 체크리스트 (Play Console 포함)
├─ README.md
│
├─ app/
│  ├─ build.gradle.kts                    # applicationId, 서명, BuildConfig 주입, 의존성
│  ├─ proguard-rules.pro                  # R8 규칙 (AdMob · Custom Tabs · WorkManager 워커 keep)
│  └─ src/main/
│     ├─ AndroidManifest.xml              # INTERNET · ACCESS_NETWORK_STATE · AD_ID · POST_NOTIFICATIONS, AdMob APPLICATION_ID
│     ├─ assets/deals.json                # 초기 번들 딜 20건 (오프라인/첫 실행용, docs/deals.json 과 동일)
│     ├─ java/com/monogrid/ttangradar/
│     │  ├─ TtangRadarApp.kt              # Application: AdMob 초기화 · 알림 채널 · WorkManager 예약
│     │  ├─ MainActivity.kt               # enableEdgeToEdge + Compose setContent
│     │  ├─ data/
│     │  │  ├─ Deal.kt                    # 딜 모델 + JSON 파싱 + 카테고리 라벨 + 3성+ 필터
│     │  │  ├─ DealRepository.kt          # 원격 FEED_URL → 캐시 → assets fallback 로드
│     │  │  ├─ SavedDealsStore.kt         # 찜한 딜 (SharedPreferences)
│     │  │  └─ NotificationSettings.kt    # 리포팅 주기 · 방해 금지 시간대 (SharedPreferences, 자정 걸침 계산)
│     │  ├─ ads/
│     │  │  └─ InterstitialAdManager.kt   # 전면 광고 — 3회당 1회 빈도 제한
│     │  ├─ notify/
│     │  │  ├─ DealCheckWorker.kt         # WorkManager CoroutineWorker: FEED_URL 확인 → 새 딜 알림
│     │  │  ├─ DealCheckScheduler.kt      # PeriodicWorkRequest 등록/갱신/취소
│     │  │  └─ DealNotifier.kt            # NotificationCompat 알림 + 알림 채널 + 이미 본 딜 id 관리
│     │  └─ ui/
│     │     ├─ theme/Theme.kt             # Material 3 라이트/다크 컬러 스킴
│     │     ├─ TtangRadarScreen.kt        # 헤더(⚙ 설정 · ↻ 새로고침) · 카테고리 탭 · 딜 카드 · 상세 시트 · 배너 광고
│     │     └─ NotificationSettingsSheet.kt # 알림/리포팅 설정 바텀시트 (주기 5종 · DND 토글/시각 · 권한 요청)
│     └─ res/
│        ├─ values/ strings.xml · colors.xml · themes.xml (+ values-night)
│        ├─ drawable/ic_stat_deal.xml     # 알림 상태바 아이콘
│        ├─ mipmap-anydpi-v26/ ic_launcher.xml · ic_launcher_round.xml (어댑티브 아이콘)
│        └─ mipmap-{mdpi..xxxhdpi}/ ic_launcher.png · ic_launcher_round.png · ic_launcher_foreground.png
│
├─ docs/                                  # ★ GitHub Pages 배포 루트 (Settings → Pages → /docs)
│  ├─ index.html                          # 랜딩(링크 모음)
│  ├─ privacy-policy.html                 # 개인정보처리방침 (store-listing 사본과 동일)
│  ├─ app-ads.txt                          # AdMob app-ads.txt 템플릿 (pub-ID 자리 표시)
│  ├─ deals.json                          # 최신 딜 피드 20건 (assets/deals.json 과 동일)
│  └─ icon_512.png                        # 랜딩용 아이콘
│
└─ store-listing/
   ├─ privacy-policy.html                 # 한국어 개인정보처리방침 (AdMob 광고 ID · 외부 링크 고지)
   ├─ app-ads.txt                         # AdMob app-ads.txt 템플릿
   ├─ store_description_ko.md             # 제목/간단·자세한 설명/출시 노트 + 데이터 보안·콘텐츠 등급·광고 가이드
   ├─ images/
   │  ├─ icon_512.png                     # 512×512 앱 아이콘
   │  ├─ feature_graphic_1024x500.png     # 1024×500 피처 그래픽
   │  ├─ screenshot_01.png                # 1080×1920 — 전체 탭
   │  ├─ screenshot_02.png                # 1080×1920 — 해외숙소 탭 + 딜 상세 시트
   │  └─ screenshot_03.png                # 1080×1920 — 찜한 딜 탭
   └─ tools/generate_brand_assets.py      # 위 이미지 + 런처 mipmap 재생성 스크립트 (Pillow)
```

---

## 3. 앱 기능 요약

| 기능 | 구현 |
|---|---|
| 카테고리 탭 | 전체 / 해외숙소 3성+ / 국내숙소 3성+ / 항공권 / 입장권 / 기타 / 찜한 딜 (건수 배지) |
| 딜 목록 | 원격 피드 `BuildConfig.FEED_URL` → SharedPreferences 캐시 → 번들 `assets/deals.json` 순 fallback |
| 딜 카드 | 카테고리·성급·출처 배지, 제목, 위치, 할인가/원가(취소선)/할인율, 일정, 상세 노트, 하트(찜) |
| 딜 상세 | 바텀시트 형태 Dialog — 상세 정보, 찜 토글, "최저가 딜 보러가기" (Chrome Custom Tabs → 실패 시 외부 브라우저) |
| **배너 광고** | 하단 고정 `AdView` (AdMob), `BuildConfig.ADMOB_BANNER_ID` |
| **전면 광고** | 딜 상세 열기·새로고침 이벤트 **3회당 1회** 노출 (`InterstitialAdManager`, `INTERSTITIAL_FREQUENCY=3`) |
| **알림/리포팅 설정** | 상단 ⚙ → 바텀시트에서 즉시 저장(SharedPreferences) · 아래 상세 |
| 새 딜 백그라운드 확인 | `WorkManager PeriodicWorkRequest` → `DealCheckWorker` → `FEED_URL` 확인 → 새 id 발견 시 `NotificationCompat` 로컬 알림 |
| 다크 모드 | 시스템 설정 연동 (Material 3 light/dark color scheme) |

### 알림/리포팅 설정 (Notification Settings)

- **리포팅 주기**: `30분` · `1시간`(기본) · `3시간` · `6시간` · `끄기`
  - `끄기` → `WorkManager.cancelUniqueWork("ttangradar_deal_check")`
  - 그 외 → `PeriodicWorkRequestBuilder<DealCheckWorker>(주기, MINUTES)` + 네트워크 연결 제약(`NetworkType.CONNECTED`)
  - 설정 변경 시 `ExistingPeriodicWorkPolicy.UPDATE`, 앱 시작 시 `KEEP` (앱을 열 때마다 다음 알림 시각이 밀리지 않도록)
- **방해 금지 시간대**: ON/OFF 토글 + 시작/종료 시각(TimePicker, 24시간제) — 기본 ON, `23:00 ~ 07:00`
  - 자정 걸침 지원: `start > end` 이면 `[start, 24:00) ∪ [00:00, end)`
  - 해당 시간대에는 워커가 피드 확인·알림을 건너뛰고, 시간대가 끝난 뒤 첫 주기에 그동안의 새 딜을 모아 알림
- **알림 권한**: Android 13+ `POST_NOTIFICATIONS` — 주기를 켤 때 자동으로 런타임 권한 요청(미허용 시 설정 시트에 "알림 허용" 버튼 표시)
- **첫 확인 처리**: 최초로 받은 피드는 "이미 본 딜 id" 기준선으로만 저장하고 알림을 보내지 않음 (첫 설치 직후 알림 폭탄 방지)
- **알림 채널**: `ttangradar_new_deals` ("새 땡처리 딜 알림", `IMPORTANCE_DEFAULT`), 탭하면 앱 실행
- **저장 위치**: `SharedPreferences("ttangradar_settings")` — `report_interval`, `dnd_enabled`, `dnd_start_minute`, `dnd_end_minute`
  (이미 본 딜 id 는 `SharedPreferences("ttangradar_notify_state")`)

---

## 4. 배포용 값 교체 지점 (중요)

| 값 | 기본값 (테스트) | 교체 위치 (우선순위 순) |
|---|---|---|
| AdMob 앱 ID | `ca-app-pub-3940256099942544~3347511713` | 환경변수 `ADMOB_APP_ID` > Gradle `-PADMOB_APP_ID` > `local.properties` > 기본값 → Manifest `${admobAppId}` |
| 배너 광고 단위 ID | `ca-app-pub-3940256099942544/6300978111` | `ADMOB_BANNER_ID` → `BuildConfig.ADMOB_BANNER_ID` |
| 전면 광고 단위 ID | `ca-app-pub-3940256099942544/1033173712` | `ADMOB_INTERSTITIAL_ID` → `BuildConfig.ADMOB_INTERSTITIAL_ID` |
| 딜 피드 URL | `https://databizexpert.github.io/ttang-radar/deals.json` | `FEED_URL` → `BuildConfig.FEED_URL` |
| 전면 광고 빈도 | `3` (3회당 1회) | `INTERSTITIAL_FREQUENCY` → `BuildConfig.INTERSTITIAL_FREQUENCY` |
| 릴리스 서명 키 | 없음 → debug 키로 서명 | `keystore.properties` 또는 환경변수 `KEYSTORE_PATH`·`KEYSTORE_PASSWORD`·`KEY_ALIAS`·`KEY_PASSWORD` (CI: `KEYSTORE_BASE64`) |
| app-ads.txt 게시자 ID | `pub-0000000000000000` | `store-listing/app-ads.txt` 및 `docs/app-ads.txt` |

- 로컬: `cp local.properties.example local.properties` 후 값 입력 (Android Studio 에서 열면 `sdk.dir` 자동 기록)
- CI(GitHub Actions): 저장소 **Settings → Secrets and variables → Actions** 에 같은 이름으로 등록
  - Secrets: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`, `ADMOB_APP_ID`, `ADMOB_BANNER_ID`, `ADMOB_INTERSTITIAL_ID`
  - Variables(선택): `FEED_URL`, `INTERSTITIAL_FREQUENCY`

### 피드 JSON 스키마 (`docs/deals.json`)

```json
[
  {
    "id": "overseas-1",
    "category": "overseas_hotel",          // overseas_hotel | hotel | flight | ticket | etc
    "title": "…",
    "stars": "5성급",                        // 숙소 3성+ 필터에 사용 (비어 있으면 통과)
    "location": "…",
    "deal_price": "1,024,501원",
    "orig_price": "1,707,501원",
    "discount": "40% 할인",
    "schedule": "2026.12.19(토)~12.20(일) 1박, 성인 2명",
    "source": "부킹닷컴",
    "url": "https://…",
    "note": "…"
  }
]
```

> 피드 파일은 `docs/deals.json` 에 두고 GitHub Pages(`https://databizexpert.github.io/ttang-radar/deals.json`)로 배포됩니다.
> 앱을 다시 빌드하지 않고 `docs/deals.json` 만 갱신·push 하면 앱 새로고침/알림 워커에 바로 반영됩니다.
> 초기 번들(`app/src/main/assets/deals.json`)도 함께 최신으로 유지하려면 같은 내용으로 복사하세요.

---

## 5. 빌드

### GitHub Actions (권장 — 1클릭)

`main`/`master` 에 push 하거나 **Actions → Build Release AAB (TtangRadar) → Run workflow**.
- JDK 17 (Temurin) + Android SDK `platforms;android-35`, `build-tools;35.0.0`
- `./gradlew bundleRelease assembleRelease`
- 아티팩트: `ttangradar-release-aab` (`app-release.aab` + `build-sha256.txt`), `ttangradar-release-apk` (`app-release.apk`)

### 로컬

```bash
export JAVA_HOME=<JDK 17>
./gradlew bundleRelease       # → app/build/outputs/bundle/release/app-release.aab
./gradlew assembleRelease     # → app/build/outputs/apk/release/app-release.apk
./gradlew assembleDebug       # → app/build/outputs/apk/debug/app-debug.apk (패키지명 .debug)
```

### 로컬 검증 이력 (2026-12-19)

| 검증 | 결과 |
|---|---|
| `assembleDebug` (Kotlin 컴파일 · 리소스 · 매니페스트 병합 · dex · 패키징) | ✅ 성공 (14.1MB APK) |
| `bundleRelease` + `assembleRelease` (릴리스 파이프라인 · AAB 서명 · debug 키 fallback) | ✅ 성공 (로컬 메모리 제약으로 R8 minify 단계만 임시 비활성 후 확인 → 최종 설정은 `isMinifyEnabled = true` 로 복원, R8 은 CI 에서 수행) |
| 매니페스트 확인 | `INTERNET`, `ACCESS_NETWORK_STATE`, `AD_ID`, `POST_NOTIFICATIONS`, AdMob `APPLICATION_ID` 메타데이터 정상 |
| `BuildConfig` 확인 | `FEED_URL = https://databizexpert.github.io/ttang-radar/deals.json`, 테스트 AdMob ID 3종 주입 확인 |

---

## 6. 출시 체크리스트

자세한 단계별 체크리스트는 [`RELEASE_CHECKLIST.md`](RELEASE_CHECKLIST.md) 를 참고하세요.
스토어 문구·데이터 보안 답변·콘텐츠 등급 설문 가이드는 `store-listing/store_description_ko.md` 에 있습니다.
