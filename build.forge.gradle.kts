plugins {
    `java-library`
    `maven-publish`
    id("net.minecraftforge.gradle") version "[6.0,6.2)"
}

stonecutter {
    const("neoforge", false)
    const("forge", true)
    replacements {
        string(true) { replace("net.neoforged.neoforge.common.ModConfigSpec", "net.minecraftforge.common.ForgeConfigSpec") }
        string(true) { replace("ModConfigSpec", "ForgeConfigSpec") }
        // MCA's 1.20.1 universal Forge jar is Architectury-relocated at runtime. Source stays on MCA's
        // net.conczin namespace and Stonecutter applies the relocation, as in Townstead.
        string(true) { replace("net.conczin.mca", "forge.net.conczin.mca") }
        string(true) { replace("net/conczin/mca", "forge/net/conczin/mca") }
    }
}

version = "${property("mod_version")}+${stonecutter.current.version}"
group = property("mod_group") as String
base.archivesName.set("pheno")

java.toolchain.languageVersion.set(JavaLanguageVersion.of(17))
java.withSourcesJar()

minecraft {
    mappings("official", "1.20.1")

    runs {
        create("client") {
            workingDirectory(project.file("run"))
            property("forge.logging.markers", "REGISTRIES")
            property("forge.logging.console.level", "debug")
            mods {
                create(property("mod_id") as String) {
                    source(sourceSets.main.get())
                }
            }
        }
        create("server") {
            workingDirectory(project.file("run"))
            property("forge.logging.markers", "REGISTRIES")
            property("forge.logging.console.level", "debug")
            mods {
                create(property("mod_id") as String) {
                    source(sourceSets.main.get())
                }
            }
        }
    }
}

repositories {
    flatDir { dirs(rootProject.file("libs")) }
    maven("https://maven.fabricmc.net/") { content { includeGroup("net.fabricmc") } }
    mavenCentral()
}

jarJar.enable()

dependencies {
    "minecraft"("net.minecraftforge:forge:1.20.1-47.3.0")
    // MCA Reborn is optional (see the NeoForge script). Resolved through flatDir so ForgeGradle can
    // deobfuscate the universal production jar; a files(...) dependency cannot be.
    compileOnly(fg.deobf("pheno.libs:minecraft-comes-alive:${property("mca_forge_version")}-universal"))
    // MCA's shared classes carry Fabric's @Environment(EnvType.CLIENT); this only lets javac resolve the enum.
    compileOnly("net.fabricmc:fabric-loader:0.16.14") { isTransitive = false }
    compileOnly(annotationProcessor("io.github.llamalad7:mixinextras-common:${property("mixin_extras_version")}")!!)
    implementation(jarJar("io.github.llamalad7:mixinextras-forge:${property("mixin_extras_version")}")) {
        jarJar.ranged(this, "[0.5.4,0.6)")
    }
    // No Sponge Mixin annotation processor: this build ships no refmap (targets
    // are hand-written SRG with remap=false), the same as Townstead.
    testImplementation(platform("org.junit:junit-bom:5.10.2"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testImplementation(files(sourceSets.main.get().compileClasspath))
}

layout.buildDirectory.set(file("${rootProject.projectDir}/.cache/pheno-build-1.20.1-forge"))

tasks.withType<ProcessResources> {
    val replaceProperties = mapOf("version" to project.version)
    inputs.properties(replaceProperties)
    filesMatching(listOf("META-INF/mods.toml")) {
        expand(replaceProperties)
    }
    exclude("META-INF/neoforge.mods.toml")
    filesMatching("pheno.mixins.json") {
        filter { it.replace("JAVA_21", "JAVA_17") }
    }
    filesMatching("pack.mcmeta") {
        filter { it.replace("\"pack_format\": 34", "\"pack_format\": 15") }
    }
    eachFile {
        if (path.contains("/tags/block/")) path = path.replace("/tags/block/", "/tags/blocks/")
        if (path.contains("/tags/item/")) path = path.replace("/tags/item/", "/tags/items/")
    }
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

tasks.named<Jar>("jar") {
    archiveClassifier.set("slim")
    manifest { attributes("MixinConfigs" to "pheno.mixins.json") }
    finalizedBy("reobfJar")
}

tasks.named<Jar>("jarJar") {
    archiveClassifier.set("")
    manifest { attributes("MixinConfigs" to "pheno.mixins.json") }
    finalizedBy("reobfJarJar")
}

publishing {
    publications {
        register<MavenPublication>("mod") {
            artifactId = "pheno"
            artifact(tasks.named("jarJar"))
            artifact(tasks.named("sourcesJar"))
        }
    }
}
