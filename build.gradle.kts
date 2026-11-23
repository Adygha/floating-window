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

plugins {
    `java-library`
    id("org.javamodularity.moduleplugin") version "2.1.0"
    id("org.openjfx.javafxplugin") version "0.1.0"
}

group = "org.eu.azmat.ezlibs"
version = "0.0.2"

repositories {
    mavenCentral()
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

dependencies {
    compileOnly("org.junit.jupiter:junit-jupiter-api:${project.property("junitVersion")}")
    compileOnly("org.hamcrest:hamcrest:${project.property("hamcrestVersion")}")
    compileOnly("org.assertj:assertj-core:${project.property("assertjVersion")}")
    compileOnly("org.testfx:testfx-core:${project.property("testfxVersion")}")
    compileOnly("org.testfx:testfx-junit5:${project.property("testfxVersion")}")

    testImplementation(platform("org.junit:junit-bom:${project.property("junitVersion")}"))
    testImplementation("org.hamcrest:hamcrest:${project.property("hamcrestVersion")}")
    testImplementation("org.assertj:assertj-core:${project.property("assertjVersion")}")
    testImplementation("org.junit.jupiter:junit-jupiter")
    testImplementation("org.testfx:testfx-core:${project.property("testfxVersion")}")
    testImplementation("org.testfx:testfx-junit5:${project.property("testfxVersion")}")

    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks {
    test {
        useJUnitPlatform()
        jvmArgs = listOf(
            "--enable-native-access=javafx.graphics",

            "--add-exports=javafx.graphics/com.sun.javafx.application=org.testfx",
            "--add-opens=javafx.graphics/com.sun.javafx.application=org.testfx",
            "--add-opens=javafx.graphics/com.sun.glass.ui=org.testfx",

            "--add-opens=org.eu.azmat.ezlibs.floatingwindow/org.eu.azmat.ezlibs.floatingwindow=org.testfx.junit5",
            "--add-opens=org.eu.azmat.ezlibs.floatingwindow/org.eu.azmat.ezlibs.floatingwindow=org.testfx"
        )
        testLogging.events("PASSED", "SKIPPED", "FAILED")
    }
    withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
    }
    compileJava {
        options.javaModuleVersion = provider { version as String }
    }
    jar {
        manifest.attributes["Implementation-Title"] = "Floating Window Library"
        manifest.attributes["Implementation-Version"] = version
    }
}

javafx {
    version = "25.0.5.1"
    modules = listOf("javafx.controls")
}
