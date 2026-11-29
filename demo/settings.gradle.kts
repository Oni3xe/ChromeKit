// chromekit demo: a tiny app that hosts the :chromekit module (the kit builds only inside an app).
// Not part of what apps consume; apps include ../android only.
pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
}
rootProject.name = "chromekit-demo"
include(":app")
include(":chromekit")
project(":chromekit").projectDir = file("../android")
