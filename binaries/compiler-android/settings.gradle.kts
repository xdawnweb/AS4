pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.PREFER_SETTINGS)
    repositories { google(); mavenCentral(); maven("https://storage.googleapis.com/download.flutter.io") }
}
plugins {
    id("com.android.application") version "9.0.0" apply false
}
rootProject.name = "AS4Android"
include(":app")
val flutterInclude = file("../ide-flutter/.android/include_flutter.groovy")
if (flutterInclude.isFile) apply(from = flutterInclude)
else throw GradleException("Generate Flutter module first: flutter create --template=module binaries/ide-flutter")
