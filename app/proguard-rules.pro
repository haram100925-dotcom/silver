# =====================================================================
# 노인필수 (kr.pe.cronya.silver) — R8 / ProGuard 규칙
# release: isMinifyEnabled = true (AGP 9.1.1 / R8 full mode)
# 기준: app/build.gradle.kts + gradle/libs.versions.toml (2026-12-31)
# =====================================================================

# 스택 트레이스 줄번호 유지 (Play Console에 mapping.txt를 올리면 원래 위치로 해독됨)
-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod
-renamesourcefileattribute SourceFile

# --- 앱 진입점: AndroidManifest.xml에 선언된 컴포넌트 ---
# 시스템/런처가 클래스 이름으로 직접 인스턴스화하므로 이름과 생성자를 유지한다.
-keep class com.example.MainActivity { *; }
-keep class com.example.widget.SeniorHomeWidgetProvider { *; }
-keep class com.example.service.RemoteSupportService { *; }
# 접근성 서비스: isServiceEnabled()가 Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES 값과
# RemoteControlAccessibilityService::class.java.name 을 문자열로 비교한다.
# 클래스 이름이 난독화되면 원격지원 접근성 서비스의 연결 상태를 찾지 못한다.
-keep class com.example.service.RemoteControlAccessibilityService { *; }

# --- ViewModel ---
# Compose viewModel() → AndroidViewModelFactory가
# SeniorViewModel(Application) 생성자를 리플렉션으로 찾는다.
# (lifecycle-viewmodel 2.8.7의 consumer 규칙이 있지만 명시적으로 한 번 더 고정)
-keep class com.example.ui.viewmodel.SeniorViewModel {
    public <init>(android.app.Application);
}

# --- Room 2.7.0 ---
# Room은 "com.example.data.local.SeniorAppDatabase_Impl"을 이름으로 찾아
# 리플렉션으로 생성한다(KClassUtil.findAndInstantiateDatabaseImpl).
# room-runtime의 consumer 규칙은 RoomDatabase 하위 클래스와 <init>만 지키므로,
# 엔티티·DAO·데이터베이스·생성된 _Impl을 패키지 단위로 함께 유지한다.
-keep class com.example.data.local.** { *; }

# --- Enum ---
# UserPreferencesRepository가 DataStore에 enum.name 문자열을 저장하고
# FontScaleLevel.valueOf(name) / WidgetFontScaleLevel.valueOf(name)으로 복원한다.
# R8 full mode의 enum unboxing과 상수 이름 변경을 막는다.
-keep enum com.example.ui.theme.FontScaleLevel { *; }
-keep enum com.example.ui.theme.WidgetFontScaleLevel { *; }
-keep enum com.example.data.model.GreetingTimeSlot { *; }

# --- OkHttp 4.10.0 ---
# jar에 포함된 okhttp3.pro가 javax.annotation / ConscryptPlatform만 dontwarn 하므로,
# OkHttp가 선택적으로 참조하는 TLS 플랫폼(BouncyCastle·OpenJSSE)의 누락 클래스 경고를 막는다.
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# --- 별도 규칙이 필요 없는 의존성 (근거) ---
# - Google Mobile Ads (play-services-ads 25.5.0): AAR proguard.txt가 ClientApi 등
#   SDK 내부 리플렉션 진입점과 선택적 API(android.telephony/MediaFeature 등) 누락 경고를
#   처리한다. UMP는 이 앱에 의존성/코드가 없다.
# - Compose / lifecycle / navigation / camera / datastore / coil: 각 AAR의 consumer 규칙을 따른다.
# - kotlinx-coroutines 1.10.2: jar의 META-INF/proguard/coroutines.pro가
#   MainDispatcherFactory·AndroidDispatcherFactory·volatile 필드 유지를 처리한다.
# - 데이터 직렬화: org.json(JSONObject/JSONArray) 수동 파싱만 사용한다.
#   Gson·Moshi·Retrofit·kotlinx.serialization, @JavascriptInterface/WebView가 없어
#   리플렉션으로 접근하는 데이터 모델이 없다. (assets/apps.json도 수동 파싱)
