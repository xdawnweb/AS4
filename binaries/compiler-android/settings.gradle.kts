pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
}
plugins {
    id("com.android.application") version "8.13.2" apply false
}
rootProject.name = "AS4Android"
include(":app")
val flutterInclude = file("../ide-flutter/.android/include_flutter.groovy")
if (!flutterInclude.isFile) {
    throw GradleException("Flutter module metadata is missing. CI must generate ide-flutter/.android first.")
}
apply(from = flutterInclude)
