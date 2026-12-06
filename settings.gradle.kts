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

// REMOVED 2026-12-06 by build fixer: foojay-resolver-convention 1.0.0 does not exist
// on the Gradle Plugin Portal (latest is 0.9.0); it is only a toolchain resolver
// and is not needed for this build (JDK 17 is supplied explicitly via JAVA_HOME).
// Original line: plugins { id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0" }

dependencyResolutionManagement {
  repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
  repositories {
    google()
    mavenCentral()
  }
}

rootProject.name = "C2R"

include(":app")
