plugins {
    id("me.polynom.plugin")
    alias(libs.plugins.kotlin.jpa)
}

polycloudPlugin {
    description = "File storage with resumable uploads"
}

dependencies {
    implementation(libs.hypersistence.utils.hibernate)

    implementation(libs.mapstruct)
    kapt(libs.mapstruct.processor)

    testImplementation(libs.bundles.spring.test)
}
