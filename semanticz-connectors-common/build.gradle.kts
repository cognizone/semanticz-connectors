plugins {
    id("semanticz.library")
    `java-test-fixtures`
    alias(libs.plugins.lombok)
}

project.description = "Connector utilities"

dependencies {
    implementation(libs.jena.arq)
    implementation(libs.jena.rdfconnection)
    implementation(libs.junit.jupiter)
    testFixturesApi(libs.junit.jupiter)
}