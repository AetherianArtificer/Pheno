# Pheno

A data-driven behaviour framework for Minecraft: powers, conditions, actions and values for data packs and other mods.

Minecraft 1.21.1 (NeoForge) and 1.20.1 (Forge).

## Building

Put the MCA Reborn jars named in `gradle.properties` in `libs/`. Pheno needs them to compile, not to run.

```
./gradlew :1.21.1-neoforge:build
./gradlew :1.20.1-forge:build
```

Jars are in `.cache/pheno-build-<version>/libs/`.

## For mod authors

Use the API in `com.aetherianartificer.pheno.api.v1`, and compile against the API jar from `./gradlew :<version>:apiJar`.

## Licence

GPL-3.0
