package pl.pabilo8.immersiveintelligence.common.block.metal_device;

import blusunrize.immersiveengineering.client.models.IOBJModelCallback;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.util.BlockRenderLayer;
import net.minecraftforge.common.property.Properties;
import pl.pabilo8.immersiveintelligence.common.block.metal_device.BlockIIFluidPipe.IIBlockTypes_FluidPipe;
import pl.pabilo8.immersiveintelligence.common.block.metal_device.tileentity.TileEntityBrassPipe;
import pl.pabilo8.immersiveintelligence.common.util.IIReference;
import pl.pabilo8.immersiveintelligence.common.util.block.BlockIITileProvider;
import pl.pabilo8.immersiveintelligence.common.util.block.IIBlockInterfaces.EnumTileProvider;
import pl.pabilo8.immersiveintelligence.common.util.block.IIBlockInterfaces.IIBlockProperties;
import pl.pabilo8.immersiveintelligence.common.util.block.IIBlockInterfaces.IITileProviderEnum;
import pl.pabilo8.immersiveintelligence.common.util.block.ItemBlockIIBase;
import pl.pabilo8.immersiveintelligence.common.util.item.IICategory;

/**
 * Registers fluid pipes and their tile entities.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 21.12.2026
 */
public class BlockIIFluidPipe extends BlockIITileProvider<IIBlockTypes_FluidPipe>
{
	public BlockIIFluidPipe()
	{
		super("fluid_pipe", Material.IRON, PropertyEnum.create("type", IIBlockTypes_FluidPipe.class), ItemBlockIIBase::new,
				IOBJModelCallback.PROPERTY, Properties.AnimationProperty);
		setHardness(3);
		setResistance(15);
		setCategory(IICategory.LOGISTICS);
		setToolTypes(IIReference.TOOL_HAMMER);
		setBlockLayer(BlockRenderLayer.CUTOUT);
	}

	public enum IIBlockTypes_FluidPipe implements IITileProviderEnum
	{
		@IIBlockProperties(oreDict = "pipeBrass")
		@EnumTileProvider(tile = TileEntityBrassPipe.class)
		BRASS
	}
}
