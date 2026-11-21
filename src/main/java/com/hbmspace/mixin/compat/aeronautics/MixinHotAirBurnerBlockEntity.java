// SPDX-FileCopyrightText: 2026 SecretAgent12
// SPDX-License-Identifier: LGPL-3.0-only
// Additional terms under GPL-3.0 section 7 apply: see NOTICE.md

package com.hbmspace.mixin.compat.aeronautics;

import com.hbmspace.compat.aeronautics.HotAirBurnerAtmosphere;
import com.hbmspace.compat.aeronautics.HotAirBurnerClient;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Create Aeronautics hot air burner (only when Aeronautics is installed): it burns only where Space lets
 * torches and fire burn. Without oxygen the burner acts as if it had no redstone signal: no flame, no
 * sound, no hot air. Sealed rooms and terraformed planets count, the server's atmosphere decides.
 */
// backport-fix: BF-147 the burner burned on the Mun
@Pseudo
@Mixin(targets = "dev.eriksonn.aeronautics.content.blocks.hot_air.hot_air_burner.HotAirBurnerBlockEntity")
public abstract class MixinHotAirBurnerBlockEntity extends BlockEntity {
    @Unique private boolean hbmspace$smothered;

    private MixinHotAirBurnerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Shadow
    public abstract void updateSignal();

    // require = 0: a changed Aeronautics must not crash the game, the burner just burns as before
    @Inject(method = "updateSignal", at = @At("HEAD"), cancellable = true, require = 0)
    private void hbmspace$checkOxygen(CallbackInfo ci) {
        if (level == null) return;
        if (level.isClientSide) {
            // In the real client world only initialize() calls this, and the client can't see sealed
            // rooms: its guess would light the flame until the next sync. The server's value stays.
            if (HotAirBurnerClient.isClientWorld(level)) ci.cancel();
            return;
        }
        hbmspace$smothered = !HotAirBurnerAtmosphere.canBurn(level, worldPosition);
    }

    @ModifyExpressionValue(
            method = "updateSignal",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/level/Level;hasNeighborSignal(Lnet/minecraft/core/BlockPos;)Z"),
            require = 0)
    private boolean hbmspace$unpoweredWithoutOxygen(boolean powered) {
        return powered && !hbmspace$smothered;
    }

    @ModifyExpressionValue(
            method = "updateSignal",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/level/Level;getBestNeighborSignal(Lnet/minecraft/core/BlockPos;)I"),
            require = 0)
    private int hbmspace$noSignalWithoutOxygen(int signal) {
        return hbmspace$smothered ? 0x0 : signal;
    }

    // The room lost its air, or terraforming gave the planet some: re-read the signal only on a change
    @Inject(method = "lazyTick", at = @At("HEAD"), require = 0)
    private void hbmspace$recheckOxygen(CallbackInfo ci) {
        if (level == null || level.isClientSide) return;
        {
            boolean smothered = !HotAirBurnerAtmosphere.canBurn(level, worldPosition);
            if (smothered != hbmspace$smothered) updateSignal();
        }
    }
}
