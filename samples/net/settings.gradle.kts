pluginManagement {
    // AGP lives on the engine plugin classpath (TeaVM-style); Plugin Portal alone cannot resolve it.
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    includeBuild("../../gradle-plugin")
}

plugins {
    id("io.github.worldsmiths.engine")
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://jitpack.io") }
    }
}

// Resolve published-looking coordinates from the monorepo via bare includeBuild (ADR-0003).
// Project names match Maven artifact ids, so Gradle auto-substitutes — no dependencySubstitution.
includeBuild("../..")

rootProject.name = "net"

include(":game")

worldsmiths {
    gameModule = ":game"
    gameClass = "io.github.worldsmiths.samples.net.NetGame"
    targets {
        desktop {
            // Portrait-ish window so desktop smoke matches phone layout proportions.
            title.set("Net")
            width.set(400)
            height.set(720)
        }
        web {
            title.set("Net")
            width.set(400)
            height.set(720)
        }
        android {
            title.set("Net")
            width.set(360)
            height.set(640)
            internet.set(true)
        }
        ios {
            title.set("Net")
            width.set(360)
            height.set(640)
        }
    }
}