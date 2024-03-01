plugins {
    alias(libs.plugins.shadow)
}

dependencies {
    implementation(libs.jedis.get())

    implementation(libs.gson.get())
    implementation(libs.googleCollections.get())
    implementation(libs.apacheCommons.get())
}

tasks {
    assemble {
        dependsOn(shadowJar)
    }
}