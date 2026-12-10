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
}

application {
    mainModule.set("Retea_Socializare")
    mainClass.set("app.StartApplication")
}