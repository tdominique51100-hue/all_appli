pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    plugins {
        id("com.android.application") version "8.11.1"
    }
}
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "maison"
include(":core")
// L'appli Android a besoin du SDK Android ; SKIP_ANDROID=1 permet de tester seulement le module core.
if (System.getenv("SKIP_ANDROID") == null) include(":app")
