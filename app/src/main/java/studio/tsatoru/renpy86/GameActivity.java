// Copyright (C) 2026 t-satoru
// SPDX-License-Identifier: GPL-3.0-or-later
package studio.tsatoru.renpy86;

/**
 * Compatibility alias for games compiled against the original runtime package.
 *
 * <p>Some existing Ren'Py games call this class through PyJNIus. Keep it available
 * after the runtime's Java package changed so those games can use the current
 * activity's inherited static bridge methods.
 */
public class GameActivity extends io.github.lovemilk2333.renpy86.GameActivity {
}
