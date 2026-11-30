// Host app so :chromekit can be built. Apps include ../android only; they do not include this project.
pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
}
rootProject.name = "chromekit-demo"
include(":app")
include(":chromekit")
project(":chromekit").projectDir = file("../android")
