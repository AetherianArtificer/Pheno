plugins {
    `java-library`
    `maven-publish`
    id("net.neoforged.moddev") version "2.0.147"
}

stonecutter {
    const("neoforge", true)
    const("forge", false)
}

version = "${property("mod_version")}+${stonecutter.current.version}"
group = property("mod_group") as String
base.archivesName.set("pheno")

java.toolchain.languageVersion.set(JavaLanguageVersion.of(21))
java.withSourcesJar()

neoForge {
    version = property("neoforge_version").toString()

    runs {
        register("client") {
            client()
            gameDirectory = rootProject.file("run")
        }
        register("server") {
            server()
            gameDirectory = rootProject.file("run")
        }
    }

    mods {
        register(property("mod_id") as String) {
            sourceSet(sourceSets.main.get())
        }
    }
}

repositories {
    mavenCentral()
}

// MCA Reborn is optional: Pheno compiles against the pinned jar in libs/ and turns its MCA
// integration on only when MCA is installed. -PwithMca adds it to dev runs for testing.
val mcaJar = rootProject.file("libs/mca-neoforge-${property("mca_jar_version")}.jar")

dependencies {
    compileOnly(files(mcaJar))
    if (providers.gradleProperty("withMca").isPresent) runtimeOnly(files(mcaJar))
    implementation(jarJar("io.github.llamalad7:mixinextras-neoforge:${property("mixin_extras_version")}")!!)
    testImplementation(platform("org.junit:junit-bom:5.10.2"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    // Unit tests touch Minecraft types (ResourceLocation, GsonHelper); moddev keeps MC as a
    // non-transitive compileOnly, so surface the main compile classpath to the test classpath.
    testImplementation(files(sourceSets.main.get().compileClasspath))
}

layout.buildDirectory.set(file("${rootProject.projectDir}/.cache/pheno-build-1.21.1-neoforge"))

tasks.withType<ProcessResources> {
    val replaceProperties = mapOf("version" to project.version)
    inputs.properties(replaceProperties)
    filesMatching(listOf("META-INF/neoforge.mods.toml")) {
        expand(replaceProperties)
    }
    exclude("META-INF/mods.toml")
}

tasks.withType<JavaCompile> { options.encoding = "UTF-8" }
tasks.withType<Test> {
    useJUnitPlatform()
    // ApiV1IsolationTest reads the compiled api/v1 classes for anything that leaks.
    systemProperty("pheno.classes", sourceSets.main.get().output.classesDirs.asPath)
}

// The public API alone, for other mods to compile against (compileOnly, never shipped by them).
tasks.register<Jar>("apiJar") {
    group = "build"
    description = "Packages com.aetherianartificer.pheno.api.v1 and the money core for consumers to compile against."
    archiveBaseName.set("pheno-api")
    archiveClassifier.set("v1")
    from(sourceSets.main.get().output) { include("com/aetherianartificer/pheno/api/v1/**", "com/aetherianartificer/pheno/money/**") }
    from(sourceSets.main.get().allSource) { include("com/aetherianartificer/pheno/api/v1/**", "com/aetherianartificer/pheno/money/**") }
    dependsOn(tasks.named("classes"))
}

// Local Maven repository for dependent mods: gradlew publishToMavenLocal, then
// compileOnly("com.aetherianartificer:pheno:<version>+1.21.1").
publishing {
    publications {
        register<MavenPublication>("mod") {
            artifactId = "pheno"
            from(components["java"])
        }
    }
}
