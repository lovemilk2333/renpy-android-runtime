// Copyright (C) 2026 t-satoru
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.lovemilk2333.renpy86;

import java.io.File;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

/**
 * Environment variables handed to Ren'Py before Python starts.
 *
 * <p>{@code RAR_*} variables are read by our main.py prelude and common override script;
 * {@code RENPY_*} variables are Ren'Py's own; {@code ANDROID_*} replace values RAPT's
 * PythonSDLActivity set for an APK with a bundled game.
 */
public final class RuntimeEnvironment {

    /** The variants Ren'Py itself picks for a phone (renpy/main.py, choose_variants). */
    static final String PHONE_VARIANTS = "small phone touch android mobile";

    private RuntimeEnvironment() {
    }

    /**
     * @param request   the game to run
     * @param logDir    where Ren'Py writes log.txt and traceback.txt (ANDROID_PUBLIC)
     * @param noOldPublic a path that must never exist; Ren'Py would otherwise prefer
     *                  {@code <ANDROID_OLD_PUBLIC>/game/saves} over the save directory
     *                  it was told to use on some code paths
     */
    public static Map<String, String> build(LaunchRequest request, File logDir, File noOldPublic) {
        Map<String, String> env = new LinkedHashMap<>();
        LaunchRequest.Settings s = request.settings;

        env.put("RAR_BASEDIR", request.folder);
        LaunchRequest.Settings settings = request.settings;
        int savedirSearchDepth = settings.savedirSearchDepth == null ? 3 : settings.savedirSearchDepth;
        File savedir = findSavedir(new File(request.folder), savedirSearchDepth);
        if (savedir != null) {
            env.put("RAR_SAVEDIR", savedir.getAbsolutePath());
        }
        if (settings.platform != null) {
            env.put("RAR_PLATFORM", settings.platform);
        }
        if (Boolean.TRUE.equals(s.recompile)) {
            env.put("RAR_COMPILE", "1");
        }

        env.put("ANDROID_PUBLIC", logDir.getAbsolutePath());
        env.put("ANDROID_OLD_PUBLIC", noOldPublic.getAbsolutePath());

        if (Boolean.TRUE.equals(s.lessMemory)) {
            env.put("RENPY_LESS_MEMORY", "1");
        }
        if (Boolean.TRUE.equals(s.lessUpdates)) {
            env.put("RENPY_LESS_UPDATES", "1");
        }
        if (Boolean.FALSE.equals(s.vsync)) {
            env.put("RENPY_GL_VSYNC", "0");
        }
        if (Boolean.TRUE.equals(s.phoneSmallVariant)) {
            env.put("RENPY_VARIANT", PHONE_VARIANTS);
        }

        putFlag(env, "RAR_HW_VIDEO", s.hwVideo);
        putFlag(env, "RAR_AUTOSAVE", s.autosave);
        return env;
    }

    /** Finds the closest existing saves/persistent pair within the configured depth. */
    static File findSavedir(File baseDir, int maxDepth) {
        if (baseDir == null || maxDepth <= 0 || !baseDir.isDirectory()) return null;

        Queue<DirectoryDepth> pending = new ArrayDeque<>();
        Set<String> visited = new HashSet<>();
        pending.add(new DirectoryDepth(baseDir, 0));
        while (!pending.isEmpty()) {
            DirectoryDepth current = pending.remove();
            String identity;
            try {
                identity = current.directory.getCanonicalPath();
            } catch (IOException e) {
                identity = current.directory.getAbsolutePath();
            }
            if (!visited.add(identity)) continue;

            File candidate = new File(current.directory, "saves");
            if (candidate.isDirectory() && new File(candidate, "persistent").isFile()) {
                return candidate;
            }

            if (current.depth >= maxDepth) continue;
            File[] children = current.directory.listFiles(File::isDirectory);
            if (children == null) continue;
            List<File> ordered = new ArrayList<>();
            for (File child : children) ordered.add(child);
            Collections.sort(ordered,
                    (left, right) -> left.getName().compareToIgnoreCase(right.getName()));
            for (File child : ordered) {
                pending.add(new DirectoryDepth(child, current.depth + 1));
            }
        }
        return null;
    }

    private static final class DirectoryDepth {
        final File directory;
        final int depth;

        DirectoryDepth(File directory, int depth) {
            this.directory = directory;
            this.depth = depth;
        }
    }

    /**
     * SDL hints, given as environment variables. SDL copies the process environment
     * once, when its main thread starts (SDL_InitMainThread), so these must be set
     * before PythonSDLActivity.onCreate, not in preparePython like the rest.
     */
    public static Map<String, String> sdlHints() {
        Map<String, String> hints = new LinkedHashMap<>();
        // Ren'Py maps the back key to rollback (K_AC_BACK in 00keymap.rpy), but SDL
        // finishes the activity on back unless this hint is set. Where the system
        // uses the back dispatcher instead (Android 16 for apps targeting it), RAPT's
        // PythonSDLActivity registers a callback that sends the key (Ren'Py 8.6.2,
        // renpy/renpy#7533).
        //
        // SDL_ANDROID_BLOCK_ON_PAUSE=0 is not needed here: librenpython's SDL_main sets
        // it before SDL starts.
        hints.put("SDL_ANDROID_TRAP_BACK_BUTTON", "1");
        return hints;
    }

    private static void putFlag(Map<String, String> env, String name, Boolean value) {
        if (value != null) {
            env.put(name, value ? "1" : "0");
        }
    }
}
