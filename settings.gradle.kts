pluginManagement {
    includeBuild("gradle-plugin")
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
        maven { url = uri("https://jitpack.io") }
    }
}

rootProject.name = "worldsmiths"

include("runtime:ws-core")
include("runtime:ws-net")
include("backends-desktop")
project(":backends-desktop").projectDir = file("backends/desktop")
include("backends-web")
project(":backends-web").projectDir = file("backends/web")
include("backends-android")
project(":backends-android").projectDir = file("backends/android")
include("backends-ios")
project(":backends-ios").projectDir = file("backends/ios")
include("bom")
include("processor")
