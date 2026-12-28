# DBuild

Gradle plugin + annotation processor for building single-project multiloader Minecraft mods (Fabric, Forge, NeoForge, Quilt) from one codebase.

## Installation

```groovy
plugins {
    id 'io.github.Akfz.dbg' version '1.1.0'
}

dependencies {
    compileOnly 'v.akfz:DBuild:1.1.0'
    annotationProcessor 'v.akfz:DBuild:1.1.0'
}
```

DBuild applies the `java-library` plugin automatically.

## Quick Start

```groovy
dbuild {
    defaultLoader = 'fabric'
    modId = 'mymod'
    modVersion = '1.0.0'
    archivesBaseName = 'mymod'

    fabric {
        devJar()
        obfJar()
        configure {
            apply plugin: 'fabric-loom'
            dependencies {
                minecraft 'com.mojang:minecraft:1.20.1'
                mappings 'net.fabricmc:yarn:1.20.1+build.10:v2'
                modImplementation 'net.fabricmc:fabric-loader:0.15.0'
            }
        }
    }

    forge {
        devJar()
        obfJar()
        configure {
            apply plugin: 'net.minecraftforge.gradle'
            dependencies {
                minecraft 'net.minecraftforge:forge:1.20.1-47.1.0'
            }
        }
    }
}
```

Build for a specific loader:

```bash
./gradlew build -Pdbuild.loader=fabric
./gradlew build -Pdbuild.loader=forge
```

For a complete working example, see the [DBuild Template](https://github.com/Akfz/DBuild-TEMPLATE).

## Features

* Single-project multiloader build (Fabric / Forge / NeoForge / Quilt)
* Per-loader source sets (`src/main/common`, `src/main/<loader>`)
* Automatic dev-jar and prod-jar generation
* Annotation processor that generates loader entry points from `@GenerateInitializer`
* `@DevOnly` / `@ProdOnly` / `@OnlyLoader` annotations with source scanning
* `@LoaderGuide` — copy method bodies into generated initializers
* Foreign metadata filtering (`fabric.mod.json`, `mods.toml`, etc.)
* Embedded dependencies support
* Global and per-loader command wrappers (`registryCommand`)
* Configuration-cache and build-cache friendly

## Configuration

### Top-level properties

```groovy
dbuild {
    defaultLoader = 'fabric'          // used when -Pdbuild.loader is not set
    modId = 'mymod'                   // required for Forge/NeoForge
    modVersion = '1.0.0'
    archivesBaseName = 'mymod'
}
```

Properties can also come from `gradle.properties` (`mod_id`, `mod_version`, `archives_base_name`).

### Loader blocks

```groovy
dbuild {
    fabric {
        configure {
            apply plugin: 'fabric-loom'
            dependencies {
                minecraft 'com.mojang:minecraft:1.20.1'
                mappings 'net.fabricmc:yarn:1.20.1+build.10:v2'
                modImplementation 'net.fabricmc:fabric-loader:0.15.0'
            }
        }
    }

    forge {
        configure {
            apply plugin: 'net.minecraftforge.gradle'
            dependencies {
                minecraft 'net.minecraftforge:forge:1.20.1-47.1.0'
            }
        }
    }

    neoforge {
        configure {
            apply plugin: 'net.neoforged.gradle.userdev'
            dependencies {
                implementation 'net.neoforged:neoforge:20.4.237'
            }
        }
    }

    quilt {
        configure {
            apply plugin: 'org.quiltmc.loom'
            dependencies {
                minecraft 'com.mojang:minecraft:1.20.1'
                mappings 'org.quiltmc:quilt-mappings:1.20.1+build.23:intermediary-v2'
                modImplementation 'org.quiltmc:quilt-loader:0.19.0'
            }
        }
    }
}
```

A loader is considered **configured** if it has a `configure {}` closure or at least one enabled helper (`devJar()`, `obfJar()`, etc.).

### Helpers

Helpers are toggled per loader:

```groovy
dbuild {
    fabric {
        devJar()
        obfJar()
        useLoaderSourceSet()
        filterForeignMetadata()
        dbuildannotations()
        embed 'com.google.code.gson:gson:2.11.0'
        dbuild '1.1.0'
        registryCommand 'runClient', 'runServer'
    }
}
```

Or applied to all loaders at once:

```groovy
dbuild {
    devJar()
    obfJar()
    useLoaderSourceSet()
    filterForeignMetadata()
    dbuildannotations()
    embed 'com.google.code.gson:gson:2.11.0'
    dbuild '1.1.0'
}
```

| Helper | What it does |
| --- | --- |
| `devJar()` | Renames the default `jar` (Fabric) or registers `<loader>DevJar` → `<base>-<version>-<loader>-dev.jar` |
| `obfJar()` | Renames `remapJar` (Fabric/Quilt) or `jar` (Forge/NeoForge) → `<base>-<version>-<loader>.jar` |
| `useLoaderSourceSet()` | Attaches `src/main/common` + `src/main/<loader>` to the main source set |
| `filterForeignMetadata()` | Excludes foreign mod-loader metadata from `processResources` |
| `dbuildannotations()` | Scans sources for `@DevOnly` / `@ProdOnly` / `@OnlyLoader` |
| `embed(...)` | Adds dependencies to the `embed` configuration, bundled into every jar |
| `dbuild(version)` | Adds `v.akfz:DBuild:<version>` as `compileOnly` + `annotationProcessor`, passes `-AmodLoaderTarget` and `-AmodId` to `compileJava` |
| `registryCommand(...)` | Registers wrapper tasks (see below) |

### Global `registryCommand`

Registers commands for **all configured loaders** at once:

```groovy
dbuild {
    registryCommand 'runClient', 'runServer', 'build'
}
```

Creates: `fabricRunClient`, `fabricRunServer`, `fabricBuild`, `forgeRunClient`, `forgeRunServer`, `forgeBuild`, etc.

Each wrapper runs in a fresh OS process:

```bash
./gradlew fabricRunClient   # runs: ./gradlew runClient -Pdbuild.loader=fabric
```

Per-loader form is also available:

```groovy
dbuild {
    fabric {
        registryCommand 'runClient', 'runServer'
    }
}
```

### Source set layout

With `useLoaderSourceSet()`:

```text
src/main/common/java/        always attached
src/main/common/resources/   always attached
src/main/fabric/java/        attached when loader=fabric
src/main/forge/java/         attached when loader=forge
src/main/neoforge/java/      attached when loader=neoforge
src/main/quilt/java/         attached when loader=quilt
```

Directories are created automatically. The default `src/main/java` is **not** included — add it back yourself if needed.

### Foreign metadata filtering

With `filterForeignMetadata()`, `processResources` excludes foreign metadata files:

| Loader | Keeps | Drops |
| --- | --- | --- |
| fabric | `fabric.mod.json` | `quilt.mod.json`, `META-INF/mods.toml`, `META-INF/neoforge.mods.toml` |
| forge | `META-INF/mods.toml` | `fabric.mod.json`, `quilt.mod.json`, `META-INF/neoforge.mods.toml` |
| neoforge | `META-INF/neoforge.mods.toml` | `fabric.mod.json`, `quilt.mod.json`, `META-INF/mods.toml` |
| quilt | `quilt.mod.json` | `fabric.mod.json`, `META-INF/mods.toml`, `META-INF/neoforge.mods.toml` |

## Annotations

### `@GenerateInitializer`

Generates loader entry points. The annotated class must have a `public void init()` method.

```java
@GenerateInitializer(loader = LoaderType.Both, modId = "mymod")
public class MyMod {
    public void init() {
        // your init code
    }
}
```

Attributes:

| Attribute | Default | Meaning |
| --- | --- | --- |
| `loader` | `LoaderType.Both` | `FabricLike`, `ForgeLike`, or `Both` |
| `modId` | *(required for Forge/NeoForge)* | Mod ID |
| `mainClass` | `NotAClass.class` | Class to instantiate (defaults to annotated class) |
| `guides` | `{}` | Classes with `@LoaderGuide` methods |
| `isClient` | `false` | Client-side only initializer |
| `packageStr` | `""` | Package for generated classes (empty = same as annotated class) |
| `addClassNameForge` | `"_forge"` | Suffix for generated Forge class |
| `addClassNameFabric` | `"_fabric"` | Suffix for generated Fabric class |

The annotation processor is driven by `-AmodLoaderTarget=<loader>` and `-AmodId=<id>`, which are passed automatically when you use `dbuild '1.1.0'`.

### `@LoaderGuide`

Method body is copied into the generated initializer for the listed loaders.

```java
public class MyGuides {
    @LoaderGuide({"fabric", "forge"})
    public void commonSetup() {
        // this body is copied into both _fabric and _forge initializers
    }
}
```

Reference from the main class:

```java
@GenerateInitializer(loader = LoaderType.Both, modId = "mymod", guides = MyGuides.class)
public class MyMod { }
```

### `@DevOnly` / `@ProdOnly` / `@OnlyLoader`

Requires `dbuildannotations()` helper.

```java
@DevOnly
public class DebugOverlay { }          // excluded from prod jar

@ProdOnly
public class ReleaseCheck { }          // excluded from dev jar

@OnlyLoader({OnlyLoader.Loader.FABRIC, OnlyLoader.Loader.QUILT})
public class FabricSpecific { }        // excluded from Forge/NeoForge
```

The scanner ignores comments and string literals, so commented-out annotations don't count.

## Tasks

| Task | Description |
| --- | --- |
| `<loader>DevJar` | Dev jar for the active loader (Fabric reuses `jar`) |
| `remapJar` (Fabric/Quilt) | Renamed to `<base>-<version>-<loader>.jar` |
| `jar` (Forge/NeoForge) | Renamed to `<base>-<version>-<loader>.jar` |
| `<loader>RunClient` | Wrapper: `./gradlew runClient -Pdbuild.loader=<loader>` |
| `<loader>RunServer` | Wrapper: `./gradlew runServer -Pdbuild.loader=<loader>` |
| `<loader>Build` | Wrapper: `./gradlew build -Pdbuild.loader=<loader>` |

All wrapper tasks are in the `dbuild` group.

## Generated Files

Annotation processor output:

```text
build/generated/sources/annotationProcessor/java/main/
└── <package>/
    └── <ClassName>_fabric.java
    └── <ClassName>_forge.java
```

Dev jar:

```text
build/libs/<base>-<version>-<loader>-dev.jar
```

Prod jar:

```text
build/libs/<base>-<version>-<loader>.jar
```

## Compatibility

1.1.0 is fully compatible with the 1.0.1 DSL — no configuration changes required.
Fixed compared to 1.0.1:

* `registryCommand` now accepts multiple commands and expands them across all configured loaders.
* Fabric `jar` is correctly classified as a dev jar (`@DevOnly` classes are no longer stripped from it).
* Quilt `obfJar` renames `remapJar` (detected by presence, not hardcoded loader name).
* `getConfiguredLoaders()` counts loaders with enabled helpers, not just `configure {}` closures.
* `dbuild '...'` helper passes `-AmodLoaderTarget` and `-AmodId` to `compileJava` automatically.
* `GradleWrapper` uses `rootDir` instead of `projectDir` (works in multi-project builds).
* `@SupportedSourceVersion` is dynamic (`latestSupported()`) — no warning on JDK 21+.
* `@LoaderGuide` preserves `import static` declarations.
* Empty `modId` for Forge/NeoForge is a compile error, not silent misbehavior.

## Template

A complete example project with Fabric + Forge + NeoForge, `@GenerateInitializer`, `@LoaderGuide`, and `@DevOnly` is available here:

[DBuild-TEMPLATE](https://github.com/Akfz/DBuild-TEMPLATE)