plugins { id("com.android.application") }

val sourceMain = rootProject.file("../../source-main")
require(sourceMain.isDirectory) { "CI must checkout the main branch into source-main." }

android {
    namespace = "org.xdawn.as4.compiler"
    compileSdk = 36
    defaultConfig {
        applicationId = "xyz.xdawnweb.actionscript4"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    sourceSets.getByName("main").java.srcDirs(
        sourceMain.resolve("compiler/java/src/main/java"),
        sourceMain.resolve("libraries/java/src/main/java"),
        sourceMain.resolve("frameworks/java/src/main/java")
    )
    sourceSets.getByName("main").assets.srcDir(sourceMain.resolve("modules/julia"))
    packaging.resources.excludes += listOf("META-INF/DEPENDENCIES", "META-INF/*.SF", "META-INF/*.RSA", "META-INF/*.DSA")
}
dependencies {
    implementation(project(":flutter"))
    implementation("com.google.code.gson:gson:2.15.0")
    implementation("org.apache.commons:commons-compress:1.27.1")
    implementation("org.tukaani:xz:1.10")
}
