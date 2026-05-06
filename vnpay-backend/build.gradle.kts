plugins {
    id("org.springframework.boot") version "3.2.4"
    id("io.spring.dependency-management") version "1.1.4"
    id("java")
}
java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}
dependencies {
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    // SendGrid Java SDK
    implementation("com.sendgrid:sendgrid-java:4.10.1")
    // Nếu cần JPA: implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    // Nếu cần Lombok: compileOnly("org.projectlombok:lombok"); annotationProcessor("org.projectlombok:lombok")
    testImplementation("org.springframework.boot:spring-boot-starter-test")
}
tasks.withType<Test> {
    useJUnitPlatform()
}