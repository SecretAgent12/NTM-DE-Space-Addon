// SPDX-FileCopyrightText: 2026 SecretAgent12
// SPDX-License-Identifier: LGPL-3.0-only
// Additional terms under GPL-3.0 section 7 apply: see NOTICE.md

package com.hbmspace.compat.sable;

import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.joml.Vector3d;

/**
 * Sealed cabins on physics builds (Create: Aeronautics, Sable sub-levels). A build's blocks, its
 * air vent and the room the vent fills all live in a plot far away, while whoever stands in the
 * cabin is in the world, where the build is drawn. This turns a world point into the plot blocks
 * drawn there, so the cabin's air reaches them. Goes through Sable Companion (bundled with the
 * core): without Sable no build is ever found and nothing changes.
 */
public final class ShipCabins {

    /** Half the size of the box builds are looked up with: a build counts when its bounds hold the point. */
    private static final double CABIN_PROBE = 0x1p-4;

    private ShipCabins() {}

    /** The plot block of every build drawn at the world point {@code (x, y, z)}; usually none. */
    public static List<BlockPos> plotsAt(Level level, double x, double y, double z) {
        List<BlockPos> plots = List.of();
        BoundingBox3d probe =
                new BoundingBox3d(
                        x - CABIN_PROBE, y - CABIN_PROBE, z - CABIN_PROBE,
                        x + CABIN_PROBE, y + CABIN_PROBE, z + CABIN_PROBE);
        for (SubLevelAccess sub : SableCompanion.INSTANCE.getAllIntersecting(level, probe)) {
            {
                Vector3d local = new Vector3d(x, y, z);
                sub.logicalPose().transformPositionInverse(local, local);
                if (plots.isEmpty()) plots = new ArrayList<>(0x2);
                plots.add(BlockPos.containing(local.x, local.y, local.z));
            }
        }
        return plots;
    }

    /**
     * A point and a direction in a build's plot, turned to where the build is drawn and how it is
     * turned: {@code {point, direction}}. Null when the point isn't on a build.
     */
    public static Vec3 @Nullable [] toWorld(Level level, Vec3 at, Vec3 dir) {
        SubLevelAccess sub = SableCompanion.INSTANCE.getContaining(level, BlockPos.containing(at));
        if (null == sub) return null;
        Vec3 from = sub.logicalPose().transformPosition(at);
        return new Vec3[] {from, sub.logicalPose().transformPosition(at.add(dir)).subtract(from)};
    }
}
