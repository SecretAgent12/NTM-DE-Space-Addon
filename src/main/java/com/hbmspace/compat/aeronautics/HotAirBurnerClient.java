// SPDX-FileCopyrightText: 2026 SecretAgent12
// SPDX-License-Identifier: LGPL-3.0-only
// Additional terms under GPL-3.0 section 7 apply: see NOTICE.md

package com.hbmspace.compat.aeronautics;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;

/**
 * Client only: call it only when {@code level.isClientSide}, so a dedicated server never loads it.
 * Ponder scenes and Create contraptions have their own levels and are not the client world.
 */
public final class HotAirBurnerClient {
    private HotAirBurnerClient() {}

    public static boolean isClientWorld(Level level) {
        return level instanceof ClientLevel;
    }
}
