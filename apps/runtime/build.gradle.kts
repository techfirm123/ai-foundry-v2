import org.gradle.api.tasks.Copy
import org.gradle.api.tasks.Exec
import org.gradle.language.jvm.tasks.ProcessResources
import org.springframework.boot.gradle.tasks.bundling.BootJar

plugins {
    java
    alias(libs.plugins.spring.boot)
    alias(libs.plugins.spring.dependency.management)
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

dependencies {
    implementation(platform("org.springframework.boot:spring-boot-dependencies:4.2.1"))

    implementation(project(":platform:contracts"))
    implementation(project(":platform:application-registry"))
    implementation(project(":platform:model-catalog"))
    implementation(project(":platform:provider-management"))
    implementation(project(":platform:conversations"))
    implementation(project(":platform:chat-orchestration"))

    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.springframework.boot:spring-boot-starter-jdbc")

    implementation(libs.sqlite.jdbc)

    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation(libs.archunit.junit5)
}

tasks.test {
    useJUnitPlatform()
}

val frontendRoot = rootProject.layout.projectDirectory.dir("frontend")
val generatedFrontendResources =
    layout.buildDirectory.dir("generated/frontend-resources")

val buildAgentVerseFrontend = tasks.register<Exec>("buildAgentVerseFrontend") {
    workingDir(rootProject.projectDir)
    commandLine("pnpm", "--filter", "@foundry/agentverse", "build")
}

val buildFoundryStudioFrontend = tasks.register<Exec>("buildFoundryStudioFrontend") {
    workingDir(rootProject.projectDir)
    commandLine("pnpm", "--filter", "@foundry/studio", "build")
}

val copyAgentVerseFrontend = tasks.register<Copy>("copyAgentVerseFrontend") {
    dependsOn(buildAgentVerseFrontend)
    from(frontendRoot.dir("apps/agentverse/dist"))
    into(generatedFrontendResources.map { it.dir("static/agentverse") })
}

val copyFoundryStudioFrontend = tasks.register<Copy>("copyFoundryStudioFrontend") {
    dependsOn(buildFoundryStudioFrontend)
    from(frontendRoot.dir("apps/foundry-studio/dist"))
    into(generatedFrontendResources.map { it.dir("static/studio") })
}

sourceSets {
    main {
        resources.srcDir(generatedFrontendResources)
    }
}

tasks.named<ProcessResources>("processResources") {
    dependsOn(copyAgentVerseFrontend, copyFoundryStudioFrontend)
}

tasks.named<BootJar>("bootJar") {
    archiveFileName.set("ai-foundry-runtime.jar")
}
