plugins {
    alias(libs.plugins.android.application)
    id("jacoco")
}

repositories {
    google()
    mavenCentral()
}

android {
    namespace = "io.github.stuartyboarder.kardworkbench.androidapp"
    compileSdk = 36

    defaultConfig {
        applicationId = "io.github.stuartyboarder.kardworkbench.androidapp"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = project.version.toString()
    }

    buildFeatures {
        viewBinding = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "META-INF/INDEX.LIST"
            excludes += "META-INF/DEPENDENCIES"
        }
    }
}

dependencies {
    implementation(project(":core"))
    implementation(project(":android"))
    implementation(libs.androidx.activity)
    implementation(libs.androidx.appcompat)

    testImplementation(libs.bundles.testing)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}
