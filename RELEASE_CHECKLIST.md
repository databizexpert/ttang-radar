# ✅ 땡처리 레이더 — 빌드 · 출시 체크리스트 (RELEASE_CHECKLIST)

> 대상: `com.monogrid.ttangradar` (땡처리 레이더 / TtangRadar) v1.0.0
> 작성: 2026-12-19 · 저장소: `databizexpert/ttang-radar` · GitHub Pages: `https://databizexpert.github.io/ttang-radar/`

---

## A. 출시 전 준비 (계정·값 교체)

### A-1. AdMob (Google AdMob 콘솔)
- [ ] AdMob 계정 생성/로그인 (결제 프로필·세금 정보 등록)
- [ ] **앱 추가**: Android · "Play 스토어에 앱이 게시되어 있지 않음" → 앱 이름 `땡처리 레이더`
- [ ] **광고 단위 발급 2종**
  - [ ] 배너 — "배너" → `ADMOB_BANNER_ID`
  - [ ] 전면 — "전면 광고" → `ADMOB_INTERSTITIAL_ID`
- [ ] AdMob 앱 ID `ca-app-pub-############~##########` 확인 → `ADMOB_APP_ID`
- [ ] (권장) AdMob > 개인정보 보호 및 메시지(UMP) — EEA/영국 등 사용자 동의 메시지 필요 여부 검토
- [ ] (권장) 광고 고급 설정 > 콘텐츠 필터링 — 성인/도박/데이트 등 카테고리 차단
- [ ] **게시자 ID** 확인 → `store-listing/app-ads.txt` 및 `docs/app-ads.txt` 의 `pub-0000000000000000` 교체

### A-2. GitHub 저장소 · GitHub Pages
- [ ] 저장소 `databizexpert/ttang-radar` 루트에 이 프로젝트(`02_App_TtangRadar/` 내용물) push
  - `.github/`, `app/`, `gradle/`, `gradlew`, `gradlew.bat`, `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `docs/`, `store-listing/`, `README.md`, `RELEASE_CHECKLIST.md`, `local.properties.example`, `keystore.properties.example`, `.gitignore` 포함
  - `local.properties`, `keystore.properties`, `*.jks`, `build/`, `.gradle/` 는 `.gitignore` 로 자동 제외
- [ ] **Settings → Pages**: Source = `Deploy from a branch` → Branch `main` / `/docs`
- [ ] 배포 확인
  - [ ] `https://databizexpert.github.io/ttang-radar/` (랜딩)
  - [ ] `https://databizexpert.github.io/ttang-radar/deals.json` (JSON 배열 20건, 200 OK)
  - [ ] `https://databizexpert.github.io/ttang-radar/privacy-policy.html`
  - [ ] `https://databizexpert.github.io/ttang-radar/app-ads.txt` (실제 pub-ID 로 교체 후)

### A-3. 업로드 키(키스토어) — 최초 1회
- [ ] 키스토어 생성
  ```bash
  keytool -genkeypair -v -keystore upload-keystore.jks -alias ttangradar \
          -keyalg RSA -keysize 2048 -validity 10000
  ```
- [ ] **키스토어 파일·비밀번호를 안전한 곳에 백업** (분실 시 업로드 키 재설정 필요)
- [ ] base64 인코딩: `base64 -i upload-keystore.jks | tr -d '\n'` (macOS) / `base64 -w0 upload-keystore.jks` (Linux)
- [ ] GitHub **Settings → Secrets and variables → Actions** 등록

| 종류 | 이름 | 값 |
|---|---|---|
| Secret | `KEYSTORE_BASE64` | 키스토어 base64 문자열 |
| Secret | `KEYSTORE_PASSWORD` | 키스토어 비밀번호 |
| Secret | `KEY_ALIAS` | `ttangradar` (생성 시 지정한 alias) |
| Secret | `KEY_PASSWORD` | 키 비밀번호 |
| Secret | `ADMOB_APP_ID` | 실제 AdMob 앱 ID |
| Secret | `ADMOB_BANNER_ID` | 실제 배너 광고 단위 ID |
| Secret | `ADMOB_INTERSTITIAL_ID` | 실제 전면 광고 단위 ID |
| Variable (선택) | `FEED_URL` | `https://databizexpert.github.io/ttang-radar/deals.json` |
| Variable (선택) | `INTERSTITIAL_FREQUENCY` | `3` |

> Secret 미등록 시에도 빌드는 성공하지만 **debug 키 서명 + 테스트 광고**로 빌드됩니다(Play 업로드 불가).

### A-4. 피드 · 번들 데이터
- [ ] `docs/deals.json` 이 최신 딜 목록인지 확인 (앱은 이 URL 을 우선 사용)
- [ ] 초기 오프라인용 `app/src/main/assets/deals.json` 을 `docs/deals.json` 과 동일하게 유지
  ```bash
  cp docs/deals.json app/src/main/assets/deals.json
  ```
- [ ] JSON 각 항목 필수 필드(`id`, `category`, `title`, `url`) 및 `category` 값 확인
  (`overseas_hotel` | `hotel` | `flight` | `ticket` | `etc`)

---

## B. 빌드 (GitHub Actions)

- [ ] 저장소에 push → **Actions → Build Release AAB (TtangRadar)** 실행 확인
  (또는 Actions → Run workflow 수동 실행)
- [ ] 로그에서 `Release keystore secret found` 확인 (debug signing warning 이 없는지)
- [ ] 아티팩트 다운로드
  - [ ] `ttangradar-release-aab` → `app-release.aab` + `build-sha256.txt`
  - [ ] `ttangradar-release-apk` → `app-release.apk` (설치 테스트용)
- [ ] (선택) 로컬 빌드: `./gradlew bundleRelease assembleRelease`
- [ ] **실기기 스모크 테스트** (`app-release.apk` 또는 Android Studio Run)
  - [ ] 첫 실행 시 번들 딜 20건 표시 → 잠시 후 원격 피드 업데이트 표시
  - [ ] 탭 7종(전체/해외숙소 3성+/국내숙소 3성+/항공권/입장권/기타/찜한 딜) 필터·건수 확인
  - [ ] 하트(찜) 토글 → "찜한 딜" 탭 반영, 앱 재시작 후 유지
  - [ ] 딜 카드 → 상세 시트 → "최저가 딜 보러가기" → Chrome Custom Tabs 열림
  - [ ] 하단 배너 광고 표시 (배포 ID 교체 전에는 "Test Ad" 표시)
  - [ ] 상세 열기·새로고침 3회당 전면 광고 1회 노출 확인
  - [ ] ⚙ 설정 시트: 리포팅 주기 변경 → 즉시 저장, 방해 금지 토글·시각 변경
  - [ ] Android 13+ 에서 주기 선택 시 `POST_NOTIFICATIONS` 권한 요청 표시
  - [ ] 방해 금지 시간대(현재 시각을 포함하도록 설정)에서 알림이 오지 않는지 확인
  - [ ] (선택) 알림 즉시 테스트: WorkManager 대기 없이 확인하려면 `adb shell cmd jobscheduler run -f com.monogrid.ttangradar <jobId>` 또는 테스트용으로 방해 금지 시간 밖 + 새 `id` 항목을 `docs/deals.json` 에 추가 후 주기 도래까지 대기

---

## C. Google Play Console

### C-1. 앱 만들기
- [ ] Play Console > **앱 만들기**
  - 앱 이름: `땡처리 레이더` · 기본 언어: 한국어 · 앱/게임: 앱 · 무료
  - 선언(정책): 광고 포함 등 동의 체크

### C-2. 스토어 등록정보 (기본 언어: 한국어)
`store-listing/store_description_ko.md` 의 문구를 그대로 사용
- [ ] 앱 이름 `땡처리 레이더 - 숙소·항공·입장권 핫딜` (22자 ≤ 30)
- [ ] 간단한 설명 (54자 ≤ 80)
- [ ] 자세한 설명 (1,876자 ≤ 4,000) — **알림/리포팅 설정 기능 포함**
- [ ] 출시 노트 (210자)
- [ ] 앱 아이콘 512×512: `store-listing/images/icon_512.png`
- [ ] 피처 그래픽 1024×500: `store-listing/images/feature_graphic_1024x500.png`
- [ ] 휴대폰 스크린샷: `screenshot_01~03.png` (1080×1920, 최소 2장) — 가능하면 실기기 캡처로 교체
- [ ] 카테고리: 여행 및 지역 정보 · 태그 5개
- [ ] 연락처 이메일: `databizexpert@gmail.com`
- [ ] 웹사이트: `https://databizexpert.github.io/ttang-radar/`
- [ ] 개인정보처리방침 URL: `https://databizexpert.github.io/ttang-radar/privacy-policy.html`

### C-3. 앱 콘텐츠 (정책 설문)
- [ ] **개인정보처리방침** URL 등록 (위 주소)
- [ ] **앱 액세스 권한**: 모든 기능에 제한 없음 (로그인 없음)
- [ ] **광고**: "예, 광고가 포함되어 있습니다" · 광고 ID 사용 체크
- [ ] **콘텐츠 등급**: 설문 완료 — `store_description_ko.md` 7. 가이드 참고 (폭력/성적/욕설/약물/도박/공포 모두 없음, 사용자 상호작용 없음, 광고 있음, 외부 링크 있음) → 예상 "전체 이용가"
- [ ] **타깃층 및 콘텐츠**: 연령대 **만 18세 이상** (만 13세 미만 제외 → 패밀리 정책 회피)
- [ ] **데이터 보안**: `store_description_ko.md` 6. 가이드 참고
  - [ ] 수집·공유: 기기 또는 기타 ID(광고 ID), 앱 정보 및 성능, 대략적 위치, 앱 활동(광고 상호작용) → Google AdMob, 목적: 광고/분석/사기 방지
  - [ ] 전송 중 암호화: 예 (HTTPS)
  - [ ] 데이터 삭제 요청: 이메일 `databizexpert@gmail.com` 기재
- [ ] **정부/금융 앱 아님** · **뉴스 앱 아님** 등 나머지 설문 응답
- [ ] **광고 ID 선언**: Android 광고 ID 사용 (AD_ID 권한 포함됨)
- [ ] **알림 권한**: `POST_NOTIFICATIONS` — 새 딜 리포팅 알림 용도 확인

### C-4. 테스트 트랙 (필수: 실기기 확인)
- [ ] Play Console > **테스트 > 내부 테스트**(또는 비공개 테스트) → **새 버전 만들기** → `app-release.aab` 업로드
- [ ] Play 앱 서명(Play App Signing) 사용 동의 → 업로드 키로 서명된 `.aab` 업로드 확인
- [ ] 테스터 계정(본인 이메일) 등록 → 링크로 설치 → 스모크 테스트 반복
- [ ] **실제 AdMob 광고 표시 확인** (배포 ID 교체 빌드에서 "Test Ad" 아님), 광고 단위별 노출·클릭 수 AdMob 콘솔 확인
- [ ] `app-ads.txt` 상태 확인: AdMob 콘솔 > 앱 > app-ads.txt (수일~수 주 소요, "확인됨" 확인)
- [ ] (참고) **신규 개인 개발자 계정**은 프로덕션 출시 전 **비공개 테스트 12명 · 14일** 요건이 있습니다 → 충족 후 프로덕션 신청

### C-5. 프로덕션 출시
- [ ] **프로덕션 > 새 버전 만들기** → 동일 `.aab` 업로드
- [ ] 출시 국가: 대한민국 (처음엔 1개국부터)
- [ ] **검토 제출** → 승인(보통 1~7일) 후 게시 확인
- [ ] 게시 후 Play 스토어에서 앱 이름·아이콘·스크린샷·설명 정상 표시 확인

---

## D. 출시 후 운영

- [ ] AdMob 콘솔 > 정책 센터: 경고·광고 제한(Ad limiting) 없는지 주 1회 확인
- [ ] AdMob 결제 정보·세금 서류 확인 (지급 시점: 보통 말일 기준 임계값 $100 초과 시)
- [ ] `docs/deals.json` 정기 갱신 (가격·기간 만료 딜 제거, 신규 딜 추가) — 앱 업데이트 없이 반영
- [ ] 주기적으로 앱 버전 업데이트 (versionCode/versionName 증가, `app/build.gradle.kts`)
- [ ] Play Console Android vitals — 충돌·ANR·배터리 지표 확인 (WorkManager 주기 확인 부하 포함)
- [ ] 개인정보처리방침·데이터 보안 변경 사항 발생 시 `store-listing/` + `docs/` 동시 수정

---

## E. 자주 겪는 문제

| 증상 | 원인 / 해결 |
|---|---|
| Actions 빌드는 성공했는데 Play 업로드 시 "debug로 서명됨" 오류 | `KEYSTORE_BASE64` 등 Secret 미등록 → 등록 후 재실행 |
| 앱에서 "Test Ad" 만 보임 | `ADMOB_*` Secret 미교체 → 실제 ID 등록 후 재빌드 |
| 알림이 오지 않음 | ① 주기 "끄기" ② 방해 금지 시간대 포함 ③ `POST_NOTIFICATIONS` 미허용 ④ 배터리 최적화 ⑤ 첫 확인은 기준선만 저장(알림 없음) |
| 알림이 첫 실행 직후 쏟아짐 | 최초 피드는 기준선만 저장하도록 구현되어 정상이라면 발생하지 않음 — `SharedPreferences("ttangradar_notify_state")` 초기화 여부 확인 |
| 피드가 안 바뀜 | GitHub Pages 반영 지연(1~10분) 또는 CDN 캐시 → 새로고침 후 확인, `docs/deals.json` push 여부 확인 |
| app-ads.txt "찾을 수 없음" | Play 스토어의 "웹사이트" 도메인과 파일 위치(`https://databizexpert.github.io/ttang-radar/app-ads.txt`) 불일치 여부 확인 |
| R8 관련 크래시 가능성 | `app/proguard-rules.pro` 에 WorkManager 워커 keep 규칙 포함. 릴리스 APK 에서 알림 기능 실기기 확인 필수 |
