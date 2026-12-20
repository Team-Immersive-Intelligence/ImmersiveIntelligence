package pl.pabilo8.immersiveintelligence.common.block.multiblock.wooden_multiblock.multiblock;

import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.Vec3i;
import pl.pabilo8.immersiveintelligence.ImmersiveIntelligence;
import pl.pabilo8.immersiveintelligence.common.IIContent;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.wooden_multiblock.BlockIIWoodenMultiblock.WoodenMultiblocks;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.wooden_multiblock.tileentity.TileEntitySteamEngine;
import pl.pabilo8.immersiveintelligence.common.util.IIReference;
import pl.pabilo8.immersiveintelligence.common.util.ResLoc;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.BlockIIMultiblock;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.MultiblockStuctureBase;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.util.MultiblockPOI;

/**
 * Defines the Steam Engine structure and its ports.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 07.12.2026
 */
public class MultiblockSteamEngine extends MultiblockStuctureBase<TileEntitySteamEngine>
{
	public static final String FLUID_INPUT = "fluid_input", FLUID_OUTPUT = "fluid_output", COAL_INPUT = "coal_input", ROTARY_OUTPUT = "rotary_output";
	public static final int SLOT_FUEL = 0, SLOT_BUCKET_IN = 1, SLOT_BUCKET_OUT = 2;
	public static final ResLoc WORK_ANIMATION = ResLoc.of(IIReference.RES_II, "steam_engine/work");
	public static MultiblockSteamEngine INSTANCE;

	public MultiblockSteamEngine()
	{
		super(new ResourceLocation(ImmersiveIntelligence.MODID, "multiblocks/steam_engine"));
		offset = new Vec3i(6, 0, 0);
		INSTANCE = this;
		addPOI(MultiblockPOI.FLUID_INPUT, FLUID_INPUT);
		addPOI(MultiblockPOI.FLUID_OUTPUT, FLUID_OUTPUT);
		addPOI(MultiblockPOI.ITEM_INPUT, COAL_INPUT);
		addPOI(MultiblockPOI.ROTARY_OUTPUT, ROTARY_OUTPUT);
	}

	@Override
	protected BlockIIMultiblock<?> getBlock()
	{
		return IIContent.blockWoodenMultiblock;
	}

	@Override
	protected int getMeta()
	{
		return WoodenMultiblocks.STEAM_ENGINE.getMeta();
	}

	@Override
	protected TileEntitySteamEngine getMBInstance()
	{
		return new TileEntitySteamEngine();
	}
}
