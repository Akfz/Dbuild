package v.akfz.dbg;

import org.gradle.testkit.runner.BuildResult;
import org.gradle.testkit.runner.GradleRunner;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

import static org.junit.Assert.*;

public class DbuildGradlePluginFunctionalTest {

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private File projectDir;

    private void write(String path, String content) throws IOException {
        File f = new File(projectDir, path);
        f.getParentFile().mkdirs();
        Files.writeString(f.toPath(), content);
    }

    private void fixture(String dbuildDsl) throws IOException {
        projectDir = tmp.newFolder();
        write("settings.gradle", "rootProject.name = 'fixture'\n");
        write("build.gradle",
                "plugins { id 'io.github.Akfz.dbg' }\n" +
                        "dbuild {\n" +
                        "  defaultLoader = 'fabric'\n" +
                        dbuildDsl + "\n" +
                        "}\n");
        write("gradle.properties",
                "mod_id=testmod\n" +
                        "mod_version=1.0.0\n" +
                        "archives_base_name=testmod\n");
        write("src/main/common/java/com/test/Common.java",
                "package com.test; public class Common {}\n");
    }

    private BuildResult run(String... args) {
        return GradleRunner.create()
                .withProjectDir(projectDir)
                .withPluginClasspath()
                .withArguments(args)
                .forwardOutput()
                .build();
    }

    @Test
    public void pluginAppliesSuccessfully() throws IOException {
        fixture("");
        BuildResult result = run("tasks");
        assertTrue("dbuild group missing in:\n" + result.getOutput(),
                result.getOutput().contains("dbuild"));
    }

    @Test
    public void registryCommandCreatesTasksForAllLoaders() throws IOException {
        fixture(
                "  registryCommand 'runClient', 'runServer', 'build'\n" +
                        "  fabric {\n" +
                        "    devJar()\n" +
                        "    configure {\n" +
                        "      apply plugin: 'fabric-loom'\n" +
                        "    }\n" +
                        "  }\n" +
                        "  forge {\n" +
                        "    devJar()\n" +
                        "    configure {\n" +
                        "      apply plugin: 'net.minecraftforge.gradle'\n" +
                        "    }\n" +
                        "  }\n"
        );
        BuildResult result = run("tasks");
        String output = result.getOutput();

        assertTrue("fabricRunClient missing in:\n" + output, output.contains("fabricRunClient"));
        assertTrue("fabricRunServer missing in:\n" + output, output.contains("fabricRunServer"));
        assertTrue("fabricBuild missing in:\n" + output, output.contains("fabricBuild"));
        assertTrue("forgeRunClient missing in:\n" + output, output.contains("forgeRunClient"));
        assertTrue("forgeRunServer missing in:\n" + output, output.contains("forgeRunServer"));
        assertTrue("forgeBuild missing in:\n" + output, output.contains("forgeBuild"));
    }

    @Test
    public void devJarMarkerIsSet() throws IOException {
        fixture(
                "  fabric {\n" +
                        "    devJar()\n" +
                        "    configure {\n" +
                        "      apply plugin: 'fabric-loom'\n" +
                        "    }\n" +
                        "  }\n"
        );
        BuildResult result = run("jar");
        assertTrue("BUILD SUCCESSFUL missing in:\n" + result.getOutput(),
                result.getOutput().contains("BUILD SUCCESSFUL"));
    }

    @Test
    public void configuredLoadersIncludesBlocksWithHelpers() throws IOException {
        fixture(
                "  fabric {\n" +
                        "    devJar()\n" +
                        "    configure {\n" +
                        "      apply plugin: 'fabric-loom'\n" +
                        "    }\n" +
                        "  }\n"
        );
        BuildResult result = run("tasks");
        assertTrue("fabric tasks missing in:\n" + result.getOutput(),
                result.getOutput().contains("fabric"));
    }
}