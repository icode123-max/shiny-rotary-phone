package com.kaliclient.mixin;

import com.kaliclient.KaliClient;
import net.minecraft.block.*;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Block.class)
public class XrayMixin {
    @Inject(method = "shouldDrawSide", at = @At("HEAD"), cancellable = true)
    private static void kali$xray(BlockState state, BlockState other, Direction side, CallbackInfoReturnable<Boolean> cir) {
        if (!KaliClient.active(KaliClient.Mod.XRAY)) return;
        cir.setReturnValue(state.isIn(BlockTags.DIAMOND_ORES) || state.isIn(BlockTags.IRON_ORES)
                || state.isIn(BlockTags.GOLD_ORES) || state.isOf(Blocks.ANCIENT_DEBRIS)
                || state.isOf(Blocks.CHEST) || state.isOf(Blocks.SPAWNER));
    }
}
