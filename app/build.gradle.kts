plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "tn.isims.studenthubtn.tp.studenthub"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "tn.isims.studenthubtn.tp.studenthub"
        minSdk = 24
        targetSdk = 37
        // TP 8 : version 2.0 (qualite, securite, rappels, export, tests, CI)
        //        version 2.1 (notes et moyennes, recherche globale, accessibilite, release auto)
        versionCode = 3
        versionName = "2.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}