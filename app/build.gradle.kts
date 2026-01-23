plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    id("com.google.gms.google-services")
}

android {
    namespace = "com.android.diaryapp"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.android.diaryapp"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
}

dependencies {

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.firebase.firestore)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)

    dependencies {
        // ... 상단 기본 라이브러리 (libs.androidx...)는 그대로 두세요 ...

        // 캘린더 구현용
        implementation("com.github.prolificinteractive:material-calendarview:2.0.1")

        // Firebase BoM (버전 관리를 도와줌)
        implementation(platform("com.google.firebase:firebase-bom:33.1.0"))

        // 필요한 라이브러리 추가
        implementation("com.google.firebase:firebase-analytics") // 분석
        implementation("com.google.firebase:firebase-auth-ktx")  // 로그인
        implementation("com.google.firebase:firebase-firestore-ktx") // 데이터베이스
        implementation("com.google.firebase:firebase-storage-ktx")   // 이미지 저장

        // 사이드바를 만들기 위해 설정
        //implementation("com.google.android.material:material:1.11.0")

        // 구글 로그인 라이브러리 (버전을 21.2.0 하나로 통일하세요)
        implementation("com.google.android.gms:play-services-auth:21.2.0")
    }
}