pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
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
