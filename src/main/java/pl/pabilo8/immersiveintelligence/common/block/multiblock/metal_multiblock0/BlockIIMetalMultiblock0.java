package pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock0;

import blusunrize.immersiveengineering.api.IEProperties;
import blusunrize.immersiveengineering.client.models.IOBJModelCallback;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.util.BlockRenderLayer;
import net.minecraftforge.common.property.Properties;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock0.BlockIIMetalMultiblock0.MetalMultiblocks0;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock0.multiblock.*;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock0.tileentity.*;
import pl.pabilo8.immersiveintelligence.common.util.IIReference;
import pl.pabilo8.immersiveintelligence.common.util.block.IIBlockInterfaces.EnumMultiblockProvider;
import pl.pabilo8.immersiveintelligence.common.util.block.IIBlockInterfaces.IIBlockProperties;
import pl.pabilo8.immersiveintelligence.common.util.block.IIBlockInterfaces.IITileMultiblockEnum;
import pl.pabilo8.immersiveintelligence.common.util.block.IIBlockInterfaces.TernaryValue;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.BlockIIMultiblock;

/**
 * @author Pabilo8 (pabilo@iiteam.net)
 * @updated 8.04.2020
 * @ii-approved 0.3.1
 * @since 1.05.2019
 */
public class BlockIIMetalMultiblock0 extends BlockIIMultiblock<MetalMultiblocks0>
{
	public BlockIIMetalMultiblock0()
	{
		super("metal_multiblock", Material.IRON, PropertyEnum.create("type", MetalMultiblocks0.class),
				IEProperties.FACING_HORIZONTAL,
				IEProperties.BOOLEANS[0], IEProperties.BOOLEANS[1], IEProperties.MULTIBLOCKSLAVE, IEProperties.DYNAMICRENDER,
				IOBJModelCallback.PROPERTY, Properties.AnimationProperty
		);
		setHardness(3.0F);
		setResistance(15.0F);
		setLightOpacity(0);
		setFullCube(false);
		setBlockLayer(BlockRenderLayer.CUTOUT);
		setToolTypes(IIReference.TOOL_HAMMER);
	}

	public enum MetalMultiblocks0 implements IITileMultiblockEnum
	{
		@IIBlockProperties(needsCustomState = true)
		@EnumMultiblockProvider(tile = TileEntityRadioStation.class, multiblock = MultiblockRadioStation.class)
		RADIO_STATION,
		@EnumMultiblockProvider(tile = TileEntityPrintingPress.class, multiblock = MultiblockPrintingPress.class)
		@IIBlockProperties(needsCustomState = true)
		PRINTING_PRESS,
		@EnumMultiblockProvider(tile = TileEntityDataInputMachine.class, multiblock = MultiblockDataInputMachine.class)
		@IIBlockProperties(needsCustomState = true)
		DATA_INPUT_MACHINE,
		@EnumMultiblockProvider(tile = TileEntityArithmeticLogicMachine.class, multiblock = MultiblockArithmeticLogicMachine.class)
		@IIBlockProperties(needsCustomState = true)
		ARITHMETIC_LOGIC_MACHINE,
		@EnumMultiblockProvider(tile = TileEntityChemicalBath.class, multiblock = MultiblockChemicalBath.class)
		@IIBlockProperties(needsCustomState = true)
		CHEMICAL_BATH,
		@EnumMultiblockProvider(tile = TileEntityElectrolyzer.class, multiblock = MultiblockElectrolyzer.class)
		@IIBlockProperties(needsCustomState = true)
		ELECTROLYZER,
		@EnumMultiblockProvider(tile = TileEntityPrecisionAssembler.class, multiblock = MultiblockPrecisionAssembler.class)
		@IIBlockProperties(needsCustomState = true)
		PRECISION_ASSEMBLER,
		@EnumMultiblockProvider(tile = TileEntityBallisticComputer.class, multiblock = MultiblockBallisticComputer.class)
		@IIBlockProperties(needsCustomState = true)
		BALLISTIC_COMPUTER,
		@EnumMultiblockProvider(tile = TileEntityArtilleryHowitzer.class, multiblock = MultiblockArtilleryHowitzer.class)
		@IIBlockProperties(needsCustomState = true)
		ARTILLERY_HOWITZER,

		@IIBlockProperties(hidden = TernaryValue.TRUE)
		PERISCOPE, //not implemented

		@EnumMultiblockProvider(tile = TileEntityScanningConveyor.class, multiblock = MultiblockScanningConveyor.class)
		@IIBlockProperties(needsCustomState = true)
		SCANNING_CONVEYOR,

		@EnumMultiblockProvider(tile = TileEntityFlowBattery.class, multiblock = MultiblockFlowBattery.class)
		@IIBlockProperties(needsCustomState = true)
		FLOW_BATTERY,

		@EnumMultiblockProvider(tile = TileEntitySmallChemicalReactor.class, multiblock = MultiblockSmallChemicalReactor.class)
		@IIBlockProperties(needsCustomState = true)
		SMALL_CHEMICAL_REACTOR,

		@EnumMultiblockProvider(tile = TileEntityPacker.class, multiblock = MultiblockPacker.class)
		@IIBlockProperties(needsCustomState = true)
		PACKER,

		@IIBlockProperties(hidden = TernaryValue.TRUE)
		MISSILE_SILO, //not implemented

		@EnumMultiblockProvider(tile = TileEntityAtmosphericCondenser.class, multiblock = MultiblockAtmosphericCondenser.class)
		@IIBlockProperties(needsCustomState = true)
		ATMOSPHERIC_CONDENSER
	}
}
