pluginManagement {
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

includeBuild("../..")

rootProject.name = "custom-shader"

include(":game")

worldsmiths {
    gameModule = ":game"
    gameClass = "io.github.worldsmiths.samples.customshader.CustomShaderGame"
    targets {
        desktop {
            title.set("CustomShader")
            width.set(800)
            height.set(600)
        }
        web {
            title.set("CustomShader")
            width.set(800)
            height.set(600)
        }
        android {
            title.set("CustomShader")
            width.set(800)
            height.set(600)
        }
        ios {
            title.set("CustomShader")
            width.set(800)
            height.set(600)
        }
    }
}