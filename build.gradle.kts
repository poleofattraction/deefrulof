plugins {
    java
}

group = "dev.hollowpine"
version = "1.0.0"

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(21))
}

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://mvn.lumine.io/repository/maven-public/") // ModelEngine
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:1.21.4-R0.1-SNAPSHOT")
    // Якщо в libs/ лежить ModelEngine.jar з сервера — беремо його,
    // інакше качаємо API з репозиторію (версію ставте ту, що у вас на сервері).
    val localMeg = file("libs/ModelEngine.jar")
    if (localMeg.exists()) {
        compileOnly(files(localMeg))
    } else {
        compileOnly("com.ticxo.modelengine:ModelEngine:R4.0.8")
    }
}

tasks.processResources {
    filesMatching("plugin.yml") { expand("version" to project.version) }
}
