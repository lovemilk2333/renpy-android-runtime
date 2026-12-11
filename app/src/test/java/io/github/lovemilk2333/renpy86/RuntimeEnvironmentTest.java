// Copyright (C) 2026 t-satoru
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.lovemilk2333.renpy86;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import org.junit.Test;

import java.io.File;
import java.util.Map;

public class RuntimeEnvironmentTest {

    private static final File LOGS = new File("/data/logs/x");
    private static final File NO_OLD = new File("/data/files/no-old-public");

    private static Map<String, String> envFor(String values) throws Exception {
        String payload = values == null ? null : "{\"version\":1,\"values\":" + values + "}";
        LaunchRequest r = LaunchRequest.fromExtras("/sdcard/koi", null, payload);
        return RuntimeEnvironment.build(r, LOGS, NO_OLD);
    }

    @Test
    public void alwaysSetsGameAndDirectories() throws Exception {
        Map<String, String> env = envFor(null);

        assertEquals("/sdcard/koi", env.get("RAR_BASEDIR"));
        assertFalse(env.containsKey("RAR_SAVEDIR"));
        assertFalse(env.containsKey("RAR_PLATFORM"));
        assertFalse(env.containsKey("RAR_SAVEDIR_SEARCH_DEPTH"));
        assertEquals("/data/logs/x", env.get("ANDROID_PUBLIC"));
        assertEquals("/data/files/no-old-public", env.get("ANDROID_OLD_PUBLIC"));
        // The prelude defaults to Android platform behavior and a depth of three.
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

        assertEquals("5", env.get("RAR_SAVEDIR_SEARCH_DEPTH"));
        assertEquals("linux", env.get("RAR_PLATFORM"));
        assertFalse(env.containsKey("RAR_SAVEDIR"));
    }
}
