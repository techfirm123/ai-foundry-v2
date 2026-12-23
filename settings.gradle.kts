pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}

rootProject.name = "ai-foundry-v2"

include(
    ":apps:runtime",
    ":platform:contracts",
    ":platform:application-registry",
    ":shared:primitives"
)
