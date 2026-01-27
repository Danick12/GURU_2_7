// Gradle 플러그인 관리 설정
pluginManagement {
    repositories {
    // Android 및 Google 관련 공식 라이브러리 저장소
        google {
            content {
                // Android 프레임워크 관련 그룹만 허용
                includeGroupByRegex("com\\.android.*")
                // Google 서비스 관련 라이브러리 그룹 허용
                includeGroupByRegex("com\\.google.*")
                // AndroidX 라이브러리 그룹 허용
                includeGroupByRegex("androidx.*")
            }
        }
         // Java/Kotlin 오픈소스 라이브러리 중앙 저장소
        mavenCentral()
        // Gradle 공식 플러그인 저장소
        gradlePluginPortal()
    }
}
// 의존성(라이브러리) 저장소 관리 설정
dependencyResolutionManagement {
    // 각 모듈에서 개별 repository 선언을 막고 중앙 설정만 사용하도록 강제 -> 의존성 관리 일관성 확보
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        // Android 공식 라이브러리 저장소  
        google()
        // 오픈소스 라이브러리 중앙 저장소
        mavenCentral()
        // GitHub 기반 라이브러리 사용을 위한 저장소 -> 캘린더 라이브러리 로드를 위해 필요
        maven { url = uri("https://jitpack.io") }
    }
}

rootProject.name = "DiaryApp" // 프로젝트 이름 설정
include(":app") // 포함할 모듈 정의(앱 모듈)
