pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        // 아래 줄을 꼭 추가해야 캘린더 라이브러리를 가져올 수 있습니다!
        maven { url = uri("https://jitpack.io") }
    }
}

rootProject.name = "DiaryApp"
include(":app")
