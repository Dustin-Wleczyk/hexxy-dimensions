package net.walksanator.hexdim.casting;

import at.petrak.hexcasting.api.casting.eval.CastingEnvironment;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;

public interface HexBreakBlockAware {
    void onHexcastingBreak(CastingEnvironment env, BlockPos pos, BlockState state);
}
