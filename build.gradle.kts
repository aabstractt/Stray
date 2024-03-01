import it.bitrule.plorex.script.ASpotlessPlugin
import it.bitrule.plorex.script.CommonPlugin
import it.bitrule.plorex.script.PublishPlugin

plugins {
    id("java")
    id("maven-publish")
    alias(libs.plugins.shadow)
}

group = "it.bitrule.plorex"
// TODO: Revision = Year.Month:Day.ReleaseNumber
version = findProperty("release") as String? ?: "UNSTABLE"

subprojects {
    version = rootProject.version

    apply<ASpotlessPlugin>()
    apply<PublishPlugin>()
    apply<CommonPlugin>()
    apply(plugin = "java")

    repositories {
        mavenLocal()
        maven("https://repo.unnamed.team/repository/unnamed-public/")
    }

    dependencies {
        implementation(rootProject.libs.annotations.get())
        implementation(rootProject.libs.lombok.get())
        implementation("team.unnamed:inject:2.0.0")

        annotationProcessor(rootProject.libs.lombok.get())
    }

    tasks {
        named("build") {
            dependsOn(named("spotlessApply"))
        }
    }
}