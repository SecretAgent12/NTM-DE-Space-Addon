// SPDX-FileCopyrightText: 2026 SecretAgent12
// SPDX-License-Identifier: LGPL-3.0-only
// Additional terms under GPL-3.0 section 7 apply: see NOTICE.md

package com.hbmspace.compat.aeronautics;

import com.hbmspace.handler.atmosphere.ChunkAtmosphereHandler;
import com.hbmspace.handler.atmosphere.ChunkAtmosphereManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/** Whether a Create Aeronautics hot air burner may burn here: the same oxygen rule as torches and fire. */
public final class HotAirBurnerAtmosphere {
    private HotAirBurnerAtmosphere() {}

    /** Server only. Sealed rooms and the planet's current atmosphere (terraforming) count. */
    public static boolean canBurn(Level level, BlockPos pos) {
        if (level instanceof ServerLevel server) {
            ChunkAtmosphereHandler atmosphere = ChunkAtmosphereManager.proxy;
            return atmosphere.canBreathe(atmosphere.getAtmosphere(server, pos));
        }
        return Boolean.TRUE;
    }
}
