buildscript {
    // Le plugin Android doit être chargé à la racine (avec le plugin Kotlin) ;
    // SKIP_ANDROID=1 permet de tester le module core sans accès au dépôt Google.
    if (System.getenv("SKIP_ANDROID") == null) {
        repositories {
            google()
            mavenCentral()
        }
        dependencies { classpath("com.android.tools.build:gradle:8.11.1") }
    }
}

plugins {
    kotlin("jvm") version "2.2.0" apply false
    kotlin("android") version "2.2.0" apply false
    kotlin("plugin.serialization") version "2.2.0" apply false
    kotlin("plugin.compose") version "2.2.0" apply false
}
