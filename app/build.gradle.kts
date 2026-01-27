plugins {
    // Android Application 플러그인 -> 해당 모듈을 실제 Android 앱으로 빌드하기 위한 필수 플러그인
    alias(libs.plugins.android.application)
    // Kotlin Android 플러그인 -> Kotlin 기반 Android 개발 환경 구성
    alias(libs.plugins.kotlin.android)
    // Google Services 플러그인 -> Firebase, Google API 연동을 위한 설정 플러그인
    id("com.google.gms.google-services")
}

android {
    // 서명 설정
    signingConfigs {
        // 디버그 빌드용 기본 서명 키 설정 -> 개발 단계에서 안정적인 실행 및 테스트를 위해 강제 지정
        getByName("debug") { 
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }
    // 앱 기본 설정
    namespace = "com.android.diaryapp"
    compileSdk = 36

    defaultConfig {
        // 애플리케이션 고유 ID
        applicationId = "com.android.diaryapp"
        // 최소 지원 Android 버전
        minSdk = 24
        // 타겟 SDK 버전
        targetSdk = 36
        // 앱 버전 관리 정보
        versionCode = 1
        versionName = "1.0"

        // 테스트 러너 설정
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    // 빌드 타입 설정
    buildTypes {
        // 릴리즈 빌드 설정
        release {
            isMinifyEnabled = false  // 코드 난독화 비활성화

            // ProGuard 설정 파일 
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
         // 디버그 빌드 설정
        getByName("debug") {
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    // 컴파일 옵션
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    // Kotlin 컴파일 타겟 JVM 설정
    kotlinOptions {
        jvmTarget = "11"
    }
}

// 의존성(라이브러리) 관리
dependencies {
    // 1. 기본 라이브러리 (Version Catalog 사용)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.firebase.firestore)

    // 2. 캘린더 라이브러리
    implementation("com.github.prolificinteractive:material-calendarview:2.0.1")

    // 3. Firebase 설정 (BOM 사용)
    implementation(platform("com.google.firebase:firebase-bom:33.1.0"))
    implementation("com.google.firebase:firebase-analytics")
    implementation("com.google.firebase:firebase-auth-ktx")
    implementation("com.google.firebase:firebase-firestore-ktx")
    implementation("com.google.firebase:firebase-storage-ktx")

    // 4. 구글 로그인
    implementation("com.google.android.gms:play-services-auth:21.2.0")

    // 5. 프로필 사진 로딩 (Glide)
    implementation("com.github.bumptech.glide:glide:4.16.0")
    annotationProcessor("com.github.bumptech.glide:compiler:4.16.0")

    // 테스트용
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    //스플래시 설정
    implementation("androidx.core:core-splashscreen:1.0.1")
}
