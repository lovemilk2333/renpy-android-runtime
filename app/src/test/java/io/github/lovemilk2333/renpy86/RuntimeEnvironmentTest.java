// Copyright (C) 2026 t-satoru
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.lovemilk2333.renpy86;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Map;

public class RuntimeEnvironmentTest {

    private static final File LOGS = new File("/data/logs/x");
    private static final File NO_OLD = new File("/data/files/no-old-public");

    private static Map<String, String> envFor(String values) throws Exception {
        return envFor("/sdcard/koi", values);
    }

    private static Map<String, String> envFor(String folder, String values) throws Exception {
        String payload = values == null ? null : "{\"version\":1,\"values\":" + values + "}";
        LaunchRequest r = LaunchRequest.fromExtras(folder, null, payload);
        return RuntimeEnvironment.build(r, LOGS, NO_OLD);
    }

    @Test
    public void alwaysSetsGameAndDirectories() throws Exception {
        Map<String, String> env = envFor(null);

        assertEquals("/sdcard/koi", env.get("RAR_BASEDIR"));
        assertFalse(env.containsKey("RAR_SAVEDIR"));
        assertFalse(env.containsKey("RAR_PLATFORM"));
        assertEquals("/data/logs/x", env.get("ANDROID_PUBLIC"));
        assertEquals("/data/files/no-old-public", env.get("ANDROID_OLD_PUBLIC"));
        assertEquals(3, env.size());
    }

    @Test
    public void sdlHintsTrapBack() {
        Map<String, String> hints = RuntimeEnvironment.sdlHints();

        assertEquals("1", hints.get("SDL_ANDROID_TRAP_BACK_BUTTON"));
        assertEquals(1, hints.size());
    }

    @Test
    public void mapsEnabledSwitches() throws Exception {
        Map<String, String> env = envFor("{"
                + "\"less_memory\":true,\"less_updates\":true,\"vsync\":false,"
                + "\"phone_small_variant\":true,\"recompile\":true,"
                + "\"hw_video\":\"on\",\"autosave\":\"off\"}");

        assertEquals("1", env.get("RENPY_LESS_MEMORY"));
        assertEquals("1", env.get("RENPY_LESS_UPDATES"));
        assertEquals("0", env.get("RENPY_GL_VSYNC"));
        assertEquals(RuntimeEnvironment.PHONE_VARIANTS, env.get("RENPY_VARIANT"));
        assertEquals("1", env.get("RAR_COMPILE"));
        assertEquals("1", env.get("RAR_HW_VIDEO"));
        assertEquals("0", env.get("RAR_AUTOSAVE"));
    }

    @Test
    public void disabledSwitchesLeaveRenPyDefaults() throws Exception {
        Map<String, String> env = envFor("{"
                + "\"less_memory\":false,\"less_updates\":false,\"vsync\":true,"
                + "\"phone_small_variant\":false,\"recompile\":false,"
                + "\"hw_video\":\"game\",\"autosave\":\"game\"}");

        // Ren'Py tests these for presence, so "off" must mean "not set".
        assertFalse(env.containsKey("RENPY_LESS_MEMORY"));
        assertFalse(env.containsKey("RENPY_LESS_UPDATES"));
        assertFalse(env.containsKey("RENPY_GL_VSYNC"));
        assertFalse(env.containsKey("RENPY_VARIANT"));
        assertFalse(env.containsKey("RAR_COMPILE"));
        assertFalse(env.containsKey("RAR_HW_VIDEO"));
        assertFalse(env.containsKey("RAR_AUTOSAVE"));
        assertEquals(3, env.size());
    }

    @Test
    public void exportsSaveSearchAndPlatformSettings() throws Exception {
        Map<String, String> env = envFor("{\"savedir_search_depth\":\"5\",\"platform\":\"linux\"}");

        assertEquals("linux", env.get("RAR_PLATFORM"));
        assertFalse(env.containsKey("RAR_SAVEDIR"));
    }

    @Test
    public void discoversGameSavesAndPrefersClosestPersistentDirectory() throws Exception {
        File root = Files.createTempDirectory("rar-savedir").toFile();
        try {
            File near = new File(root, "game/saves");
            File far = new File(root, "game/subfolder/saves");
            assertTrue(near.mkdirs());
            assertTrue(far.mkdirs());
            assertTrue(new File(near, "persistent").createNewFile());
            assertTrue(new File(far, "persistent").createNewFile());

            Map<String, String> env = envFor(root.getAbsolutePath(), null);

            assertEquals(near.getAbsolutePath(), env.get("RAR_SAVEDIR"));
        } finally {
            deleteTree(root);
        }
    }

    @Test
    public void disabledSearchDoesNotSelectGameSaves() throws Exception {
        File root = Files.createTempDirectory("rar-savedir-disabled").toFile();
        try {
            File saves = new File(root, "game/saves");
            assertTrue(saves.mkdirs());
            assertTrue(new File(saves, "persistent").createNewFile());

            Map<String, String> env = envFor(root.getAbsolutePath(), "{\"savedir_search_depth\":\"0\"}");

            assertFalse(env.containsKey("RAR_SAVEDIR"));
        } finally {
            deleteTree(root);
        }
    }

    private static void deleteTree(File file) {
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) deleteTree(child);
        }
        //noinspection ResultOfMethodCallIgnored
        file.delete();
    }
}
