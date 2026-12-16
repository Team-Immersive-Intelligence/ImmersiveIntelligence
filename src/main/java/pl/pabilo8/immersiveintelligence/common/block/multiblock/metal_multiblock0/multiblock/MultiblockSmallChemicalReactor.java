package pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock0.multiblock;

import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.Vec3i;
import pl.pabilo8.immersiveintelligence.ImmersiveIntelligence;
import pl.pabilo8.immersiveintelligence.common.IIContent;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock0.BlockIIMetalMultiblock0.MetalMultiblocks0;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock0.tileentity.TileEntitySmallChemicalReactor;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.BlockIIMultiblock;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.MultiblockStuctureBase;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.util.MultiblockPOI;

/**
 * @author Avalon (avalon@iiteam.net)
 * @since 14.11.2026
 */
public class MultiblockSmallChemicalReactor extends MultiblockStuctureBase<TileEntitySmallChemicalReactor>
{
	public static MultiblockSmallChemicalReactor INSTANCE;

	public static final int SLOT_ITEM_INPUT = 0, SLOT_ITEM_OUTPUT = 1, SLOT_CATALYST = 2;
	public static final int SLOT_TANK_INPUT_1_BUCKET_INPUT = 3, SLOT_TANK_INPUT_1_BUCKET_OUTPUT = 4;
	public static final int SLOT_TANK_INPUT_2_BUCKET_INPUT = 5, SLOT_TANK_INPUT_2_BUCKET_OUTPUT = 6;
	public static final int SLOT_TANK_OUTPUT_1_BUCKET_INPUT = 7, SLOT_TANK_OUTPUT_1_BUCKET_OUTPUT = 8;

	public MultiblockSmallChemicalReactor()
	{
		super(new ResourceLocation(ImmersiveIntelligence.MODID, "multiblocks/small_chemical_reactor"));
		offset = new Vec3i(1, 0, 0);
		INSTANCE = this;

		addPOI(MultiblockPOI.FLUID_INPUT, "fluid_input_1", "fluid_input_2");
		addPOI(MultiblockPOI.FLUID_OUTPUT, "fluid_output");
		addPOI(MultiblockPOI.REDSTONE_INPUT, "redstone");
		addPOI(MultiblockPOI.ENERGY_INPUT, "energy");
		addPOI(MultiblockPOI.ITEM_INPUT, "catalyst_input", "item_input");
		addPOI(MultiblockPOI.ITEM_OUTPUT, "item_output");
	}

	@Override
	protected BlockIIMultiblock<?> getBlock()
	{
		return IIContent.blockMetalMultiblock0;
	}

	@Override
	protected int getMeta()
	{
		return MetalMultiblocks0.SMALL_CHEMICAL_REACTOR.getMeta();
	}

	@Override
	protected TileEntitySmallChemicalReactor getMBInstance()
	{
		return new TileEntitySmallChemicalReactor();
	}
}
