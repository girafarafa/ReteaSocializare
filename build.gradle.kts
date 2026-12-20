plugins {
    id("java")
    id("application")
    id("org.openjfx.javafxplugin") version "0.1.0"
}

group = "org.example"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

dependencies {
    implementation("org.postgresql:postgresql:42.7.10")

    testImplementation("org.junit.jupiter:junit-jupiter:5.10.2")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testImplementation("org.mockito:mockito-core:5.11.0")
    testImplementation("org.mockito:mockito-junit-jupiter:5.11.0")
}

java {
    modularity.inferModulePath.set(true)
}

javafx {
    version = "21"
    modules = listOf("javafx.controls", "javafx.fxml")
}

sourceSets {
    main {
        java {
            setSrcDirs(listOf("src"))
        }
        resources {
            setSrcDirs(listOf("src/resources"))
        }
    }
    test {
        java {
            setSrcDirs(listOf("test"))
        }
    }
}

application {
    mainModule.set("Retea_Socializare")
    mainClass.set("app.StartApplication")
}

tasks.compileTestJava {
    modularity.inferModulePath.set(false)
}

tasks.test {
    useJUnitPlatform()
    modularity.inferModulePath.set(false)
}