package pl.pabilo8.immersiveintelligence.common.block.rotary_device;

import blusunrize.immersiveengineering.api.IEProperties;
import blusunrize.immersiveengineering.client.models.IOBJModelCallback;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.util.BlockRenderLayer;
import pl.pabilo8.immersiveintelligence.common.block.rotary_device.BlockIIMechanicalDevice.IIBlockTypes_MechanicalDevice;
import pl.pabilo8.immersiveintelligence.common.block.rotary_device.tileentity.TileEntityElectricEngine;
import pl.pabilo8.immersiveintelligence.common.block.rotary_device.tileentity.TileEntityTransmissionBox;
import pl.pabilo8.immersiveintelligence.common.block.rotary_device.tileentity.TileEntityTransmissionBoxCreative;
import pl.pabilo8.immersiveintelligence.common.util.IIReference;
import pl.pabilo8.immersiveintelligence.common.util.block.BlockIITileProvider;
import pl.pabilo8.immersiveintelligence.common.util.block.IIBlockInterfaces.EnumTileProvider;
import pl.pabilo8.immersiveintelligence.common.util.block.IIBlockInterfaces.IIBlockProperties;
import pl.pabilo8.immersiveintelligence.common.util.block.IIBlockInterfaces.IITileProviderEnum;
import pl.pabilo8.immersiveintelligence.common.util.block.IIBlockInterfaces.TernaryValue;
import pl.pabilo8.immersiveintelligence.common.util.block.ItemBlockIIBase;
import pl.pabilo8.immersiveintelligence.common.util.item.IICategory;

/**
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 17.05.2019
 */
public class BlockIIMechanicalDevice extends BlockIITileProvider<IIBlockTypes_MechanicalDevice>
{
	public BlockIIMechanicalDevice()
	{
		super("mechanical_device", Material.WOOD, PropertyEnum.create("type", IIBlockTypes_MechanicalDevice.class), ItemBlockIIBase::new,
				IEProperties.FACING_ALL, IOBJModelCallback.PROPERTY);
		setHardness(3.0F);
		setResistance(15.0F);
		setCategory(IICategory.ROTARY);
		setFullCube(true);
		setBlockLayer(BlockRenderLayer.CUTOUT_MIPPED);
		setToolTypes(IIReference.TOOL_HAMMER);
	}

	public enum IIBlockTypes_MechanicalDevice implements IITileProviderEnum
	{
		@EnumTileProvider(tile = TileEntityTransmissionBox.class)
		WOODEN_TRANSMISSION_BOX,
		@EnumTileProvider(tile = TileEntityTransmissionBoxCreative.class)
		CREATIVE_TRANSMISSION_BOX,
		@IIBlockProperties(fullCube = TernaryValue.FALSE)
		@EnumTileProvider(tile = TileEntityElectricEngine.class)
		ELECTRIC_ENGINE
	}
}
