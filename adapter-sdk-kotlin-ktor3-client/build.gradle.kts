plugins {
    id("oslonokkelen.kotlin-library")
}

description = "Ktor client for fetching public keys"

dependencies {
    api(libs.nimbus.jose.jwt)
    api(libs.ktor.client.core)
}
