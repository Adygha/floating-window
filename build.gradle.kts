/*********************************************************************************
 * Copyright © 2026 Janty Azmat. All Rights Reserved.
 * --
 * DISCLAIMER:
 * THIS DISCLAIMER IS NOT A LICENSE AND DOES NOT GRANT ANY RIGHTS OR PERMISSIONS.
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS “AS IS”
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE
 * LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 ********************************************************************************/

val projGroup = providers.gradleProperty("projGroup").get()
val projVersion = providers.gradleProperty("projVersion").get()

val javaLanguageVersion = providers.gradleProperty("javaLanguageVersion").get()
val javaFxVersion = providers.gradleProperty("javaFxVersion").get()

val junitVersion = providers.gradleProperty("junitVersion").get()
val testfxVersion = providers.gradleProperty("testfxVersion").get()
val hamcrestVersion = providers.gradleProperty("hamcrestVersion").get()
val assertjVersion = providers.gradleProperty("assertjVersion").get()
val monocleVersion = providers.gradleProperty("monocleVersion").get()

val isHeadlessTest = providers.gradleProperty("isHeadlessTest").get().toBooleanStrict()

plugins {
    `java-library`
    `maven-publish`
    id("org.javamodularity.moduleplugin")
    id("org.openjfx.javafxplugin")
}

group = projGroup
version = projVersion

repositories {
    mavenCentral()
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(javaLanguageVersion)
    }
    withJavadocJar()
}

dependencies {
    compileOnly("org.junit.jupiter:junit-jupiter-api:$junitVersion")
    compileOnly("org.hamcrest:hamcrest:$hamcrestVersion")
    compileOnly("org.assertj:assertj-core:$assertjVersion")
    compileOnly("org.testfx:testfx-core:$testfxVersion")
    compileOnly("org.testfx:testfx-junit5:$testfxVersion")

    testImplementation(platform("org.junit:junit-bom:$junitVersion"))
    testImplementation("org.hamcrest:hamcrest:$hamcrestVersion")
    testImplementation("org.assertj:assertj-core:$assertjVersion")
    testImplementation("org.junit.jupiter:junit-jupiter")
    testImplementation("org.testfx:testfx-core:$testfxVersion")
    testImplementation("org.testfx:testfx-junit5:$testfxVersion")
    testImplementation("org.testfx:openjfx-monocle:$monocleVersion")

    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks {
    test {
        useJUnitPlatform()
        jvmArgs = listOf(
            "--enable-native-access=javafx.graphics",

            "--add-exports=javafx.graphics/com.sun.javafx.application=org.testfx",
            "--add-exports=javafx.graphics/com.sun.glass.ui=org.testfx.monocle",
            "--add-exports=javafx.graphics/com.sun.javafx.util=org.testfx.monocle",
            "--add-exports=javafx.base/com.sun.javafx.logging=org.testfx.monocle",

            "--add-opens=javafx.graphics/com.sun.javafx.application=org.testfx",
            "--add-opens=org.eu.azmat.ezlibs.floatingwindow/org.eu.azmat.ezlibs.floatingwindow=org.testfx.junit5",
            "--add-opens=org.eu.azmat.ezlibs.floatingwindow/org.eu.azmat.ezlibs.floatingwindow=org.testfx",
            "--add-opens=javafx.graphics/com.sun.glass.ui=org.testfx"
        )
        testLogging.events("PASSED", "SKIPPED", "FAILED")
        if (isHeadlessTest) {
            systemProperty("testfx.robot", "glass")
            systemProperty("testfx.headless", true)
            systemProperty("prism.order", "sw")
            systemProperty("prism.text", "t2k")
            systemProperty("java.awt.headless", true)
        }
    }
    withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
    }
    compileJava {
        options.javaModuleVersion = provider { version.toString() }
    }
    withType<Jar>().configureEach {
        manifest.attributes["Implementation-Title"] = "Floating Window Library"
        manifest.attributes["Implementation-Version"] = projVersion
    }
    processResources {
        exclude("**/.gitkeep")
    }
}

javafx {
    version = javaFxVersion
    modules = listOf("javafx.controls")
}

publishing {
    publications.create<MavenPublication>("floating-window-lib").from(components["java"])
    repositories.mavenLocal()
}
