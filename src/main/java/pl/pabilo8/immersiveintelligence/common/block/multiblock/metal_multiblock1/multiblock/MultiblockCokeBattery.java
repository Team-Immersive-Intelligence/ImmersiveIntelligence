package pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.multiblock;

import blusunrize.immersiveengineering.api.crafting.IngredientStack;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import pl.pabilo8.immersiveintelligence.ImmersiveIntelligence;
import pl.pabilo8.immersiveintelligence.common.IIContent;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.BlockIIMetalMultiblock1.MetalMultiblocks1;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.tileentity.TileEntityCokeBattery;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.BlockIIMultiblock;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.MultiblockStuctureBase;

import javax.annotation.Nullable;

/**
 * @author Avalon (avalon@iiteam.net)
 * @since 13.11.2026
 */

public class MultiblockCokeBattery extends MultiblockStuctureBase<TileEntityCokeBattery>
{
	public static MultiblockCokeBattery INSTANCE;

	public MultiblockCokeBattery()
	{
		super(new ResourceLocation(ImmersiveIntelligence.MODID, "multiblocks/coke_battery"));
		INSTANCE = this;
	}
	

	@Override
	protected BlockIIMultiblock<MetalMultiblocks1> getBlock()
	{
		return IIContent.blockMetalMultiblock1;
	}

	@Override
	protected int getMeta()
	{
		return MetalMultiblocks1.COKE_BATTERY.getMeta();
	}

	@Override
	protected TileEntityCokeBattery getMBInstance()
	{
		return new TileEntityCokeBattery();
	}
}
