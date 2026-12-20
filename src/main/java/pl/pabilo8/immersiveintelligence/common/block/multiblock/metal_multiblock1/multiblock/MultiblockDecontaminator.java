package pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.multiblock;

import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.Vec3i;
import pl.pabilo8.immersiveintelligence.ImmersiveIntelligence;
import pl.pabilo8.immersiveintelligence.common.IIContent;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.BlockIIMetalMultiblock1.MetalMultiblocks1;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.tileentity.decontaminator.TileEntityDecontaminator;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.BlockIIMultiblock;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.MultiblockStuctureBase;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.util.MultiblockPOI;

/**
 * Defines the structure and service ports of the Decontaminator.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 16.12.2026
 */
public class MultiblockDecontaminator extends MultiblockStuctureBase<TileEntityDecontaminator>
{
	public static MultiblockDecontaminator INSTANCE;

	public MultiblockDecontaminator()
	{
		super(new ResourceLocation(ImmersiveIntelligence.MODID, "multiblocks/decontaminator"));
		offset = new Vec3i(1, 0, 0);
		INSTANCE = this;

		//Register machine connections
		addPOI(MultiblockPOI.ENERGY_INPUT, "input_energy");
		addPOI(MultiblockPOI.FLUID_INPUT, "input_liquid");
		addPOI(MultiblockPOI.REDSTONE_INPUT, "input_redstone");
		addPOI(MultiblockPOI.DATA_INPUT, "input_data");
	}

	//--- Multiblock Components ---//

	@Override
	protected BlockIIMultiblock<MetalMultiblocks1> getBlock()
	{
		return IIContent.blockMetalMultiblock1;
	}

	@Override
	protected int getMeta()
	{
		return MetalMultiblocks1.DECONTAMINATOR.getMeta();
	}

	@Override
	protected TileEntityDecontaminator getMBInstance()
	{
		return new TileEntityDecontaminator();
	}
}
