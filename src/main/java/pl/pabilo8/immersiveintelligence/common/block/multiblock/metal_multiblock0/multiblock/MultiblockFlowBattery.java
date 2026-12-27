package pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock0.multiblock;

import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.Vec3i;
import pl.pabilo8.immersiveintelligence.ImmersiveIntelligence;
import pl.pabilo8.immersiveintelligence.common.IIContent;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock0.BlockIIMetalMultiblock0.MetalMultiblocks0;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock0.tileentity.TileEntityFlowBattery;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.BlockIIMultiblock;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.MultiblockStuctureBase;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.util.MultiblockPOI;

/**
 * Defines the Flow Battery structure and its connections.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 23.12.2026
 */
public class MultiblockFlowBattery extends MultiblockStuctureBase<TileEntityFlowBattery>
{
	public static MultiblockFlowBattery INSTANCE;
	public static final String[] PORTS = {"energy1", "energy2", "energy3", "energy4"};

	public MultiblockFlowBattery()
	{
		super(new ResourceLocation(ImmersiveIntelligence.MODID, "multiblocks/flow_battery"));
		offset = new Vec3i(2, 0, 1);
		INSTANCE = this;

		addPOI(MultiblockPOI.ENERGY, PORTS);
		addPOI(MultiblockPOI.FLUID_INPUT, "input_charged", "input_uncharged");
		addPOI(MultiblockPOI.FLUID_OUTPUT, "output_charged", "output_uncharged");
		addPOI(MultiblockPOI.DATA_INPUT, "data");
		addPOI(MultiblockPOI.REDSTONE_INPUT, "redstone");
	}

	@Override
	protected BlockIIMultiblock<?> getBlock()
	{
		return IIContent.blockMetalMultiblock0;
	}

	@Override
	protected int getMeta()
	{
		return MetalMultiblocks0.FLOW_BATTERY.getMeta();
	}

	@Override
	protected TileEntityFlowBattery getMBInstance()
	{
		return new TileEntityFlowBattery();
	}
}
