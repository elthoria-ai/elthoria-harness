pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        System.getenv("MAVEN_CENTRAL_MIRROR_URL")
            ?.takeIf { it.isNotBlank() }
            ?.let { mirrorUrl -> maven { url = uri(mirrorUrl) } }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        mavenLocal()
        System.getenv("DL4J_MAVEN_REPOSITORY_URL")
            ?.takeIf { it.isNotBlank() }
            ?.let { snapshotUrl -> maven { url = uri(snapshotUrl) } }
        google()
        System.getenv("MAVEN_CENTRAL_MIRROR_URL")
            ?.takeIf { it.isNotBlank() }
            ?.let { mirrorUrl -> maven { url = uri(mirrorUrl) } }
        mavenCentral()
    }
}

rootProject.name = "ElthoriaMobile"
include(":app")
