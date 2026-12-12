package ga.strikepractice;

import ga.strikepractice.utils.VersionUtil;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;
import java.io.File;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import static org.junit.Assert.*;

public class VersionCompatibilityTest {
    @Rule
    public final TemporaryFolder fixture = new TemporaryFolder();

    // Compile only the API surface needed by these two classes. Never put it on the plugin classpath.
    private void compile(String name, String body) throws Exception {
        File source = fixture.newFile(name + ".java");
        Files.write(source.toPath(), body.getBytes(StandardCharsets.UTF_8));
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        assertNotNull("Tests require a JDK", compiler);
        String path = fixture.getRoot().getPath();
        assertEquals(0, compiler.run(null, null, null, "-proc:none", "-classpath", path,
                "-d", path, source.getPath()));
    }

    private URLClassLoader server(String version) throws Exception {
        compile("Server", "package org.bukkit; public interface Server {}");
        compile("LegacyServer", "package org.bukkit.craftbukkit.v1_12_R1;"
                + " public class LegacyServer implements org.bukkit.Server {}");
        compile("Bukkit", "package org.bukkit; public class Bukkit {"
                + " public static String getBukkitVersion() { return \"" + version + "-R0.1-SNAPSHOT\"; }"
                + " public static Server getServer() { return new org.bukkit.craftbukkit.v1_12_R1.LegacyServer(); }}");
        compile("Block", "package org.bukkit.block; public class Block {"
                + " public Object getBlockData() { return this; }}");
        compile("PaperConfig", "package com.destroystokyo.paper; public class PaperConfig {}");

        URL production = VersionUtil.class.getProtectionDomain().getCodeSource().getLocation();
        URL[] urls = {fixture.getRoot().toURI().toURL(), production};
        return new URLClassLoader(urls, getClass().getClassLoader()) {
            @Override
            protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
                if (name.startsWith("ga.strikepractice.utils.") || name.equals("org.bukkit.Bukkit")
                        || name.equals("org.bukkit.Server") || name.equals("org.bukkit.block.Block")
                        || name.startsWith("org.bukkit.craftbukkit.") || name.equals("com.destroystokyo.paper.PaperConfig")) {
                    synchronized (getClassLoadingLock(name)) {
                        Class<?> loaded = findLoadedClass(name);
                        if (loaded == null) {
                            loaded = findClass(name);
                        }
                        if (resolve) {
                            resolveClass(loaded);
                        }
                        return loaded;
                    }
                }
                return super.loadClass(name, resolve);
            }
        };
    }

    @Test
    public void modernPaperReadsVersionBeforeResolvingNmsAndReturnsBlockData() throws Exception {
        try (URLClassLoader loader = server("1.20.4")) {
            Class<?> version = loader.loadClass("ga.strikepractice.utils.VersionUtil");
            assertEquals("1_20_R3", version.getField("NMS").get(null));
            assertTrue(version.getField("IS_13_PLUS").getBoolean(null));
            Class<?> block = loader.loadClass("org.bukkit.block.Block");
            Object value = block.getConstructor().newInstance();
            Class<?> util = loader.loadClass("ga.strikepractice.utils.BlockDataUtil");
            assertSame(value, util.getMethod("getBlockData", block).invoke(null, value));
        }
    }

    @Test
    public void legacyServerUsesPackageAndSkipsBlockData() throws Exception {
        try (URLClassLoader loader = server("1.12.2")) {
            Class<?> version = loader.loadClass("ga.strikepractice.utils.VersionUtil");
            assertEquals("1_12_R1", version.getField("NMS").get(null));
            assertFalse(version.getField("IS_13_PLUS").getBoolean(null));
            Class<?> block = loader.loadClass("org.bukkit.block.Block");
            Class<?> util = loader.loadClass("ga.strikepractice.utils.BlockDataUtil");
            assertNull(util.getMethod("getBlockData", block).invoke(null, block.getConstructor().newInstance()));
        }
    }
}
