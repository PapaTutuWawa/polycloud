plugins {
    id("me.polynom.plugin")
    alias(libs.plugins.kotlin.jpa)
}

polycloudPlugin {
    description = "Calendars and events"
}

dependencies {
    implementation(libs.hypersistence.utils.hibernate)

    implementation(libs.mapstruct)
    kapt(libs.mapstruct.processor)

    testImplementation(libs.bundles.test)
    testImplementation(libs.bundles.spring.test)
}

tasks.withType<Test> {
    useJUnitPlatform()
}