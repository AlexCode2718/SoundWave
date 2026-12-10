plugins {
    java
    id("org.springframework.boot") version "3.5.16"
    id("io.spring.dependency-management") version "1.1.7"
    id("com.vaadin") version "24.10.0"
}

group = "com.soundwave"
version = "0.0.1-SNAPSHOT"
description = "SoundWave Web Client (Vaadin)"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(17)
    }
}

repositories {
    mavenCentral()
}

dependencyManagement {
    imports {
        mavenBom("com.vaadin:vaadin-bom:24.10.0")
    }
}

// Версия Vaadin фиксирована на 24.10.0 осознанно:
// 1) в более свежих версиях (начиная с 24.10.1 / 24.9.28) в dev-режиме появилась
//    обязательная интерактивная проверка лицензии (VaadinServlet.verifyLicense ->
//    LicenseChecker): приложение открывает браузер и ждёт подтверждения на vaadin.com
//    (нужен аккаунт), по таймауту (~5 минут) завершается с LicenseException;
// 2) в версиях 24.9.x и ниже фронтенд-инструменты передают npm флаг
//    --scripts-prepend-node-path, который удалён из новых npm (проверено на npm 12.x),
//    и установка frontend-зависимостей падает.
// 24.10.0 — последняя версия без интерактивной проверки лицензии, у которой
// default dev-бандл согласован с инструментами (npm install не требуется).

dependencies {
    implementation("com.vaadin:vaadin-spring-boot-starter")
    implementation("org.springframework.boot:spring-boot-starter-validation")

    compileOnly("org.projectlombok:lombok")
    annotationProcessor("org.projectlombok:lombok")

    testImplementation("org.springframework.boot:spring-boot-starter-test")
}

tasks.withType<Test> {
    useJUnitPlatform()
}
