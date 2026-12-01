plugins {
    id("org.springframework.boot") version "3.2.5" apply false
    id("io.spring.dependency-management") version "1.1.4" apply false
}

subprojects {
    group = "cl.duoc.prestaaula"
    version = "1.0.0"

    repositories {
        mavenCentral()
    }
}
