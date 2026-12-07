package pl.pabilo8.immersiveintelligence.common.block.data_device;

import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.pabilo8.immersiveintelligence.api.data.DataPacket;
import pl.pabilo8.immersiveintelligence.api.data.IIDataTypeUtils;
import pl.pabilo8.immersiveintelligence.api.data.device.IDataDevice;
import pl.pabilo8.immersiveintelligence.api.data.types.DataTypeBoolean;
import pl.pabilo8.immersiveintelligence.common.block.data_device.tileentity.TileEntityDataRedstoneConnector;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.tileentity.TileEntityRedstoneDataInterface.ConversionSetting;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.tileentity.TileEntityRedstoneDataInterface.OutputStyle;
import pl.pabilo8.immersiveintelligence.test.GameTestBasic;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Checks the conversion rule, pulse timing and connector direction.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 02.12.2026
 */
class RedstoneConversionTest extends GameTestBasic
{
	@BeforeEach
	void setUp()
	{
		IIDataTypeUtils.registerDataTypes();
	}

	@Test
	void pulseLengthsApplyAndExpire()
	{
		ConversionSetting constant = rule(EnumDyeColor.WHITE, OutputStyle.CONSTANT);
		ConversionSetting shortPulse = rule(EnumDyeColor.RED, OutputStyle.SHORT_PULSE);
		ConversionSetting longPulse = rule(EnumDyeColor.BLUE, OutputStyle.LONG_PULSE);
		DataPacket on = new DataPacket().with('a', new DataTypeBoolean(true));
		DataPacket off = new DataPacket().with('a', new DataTypeBoolean(false));
		RedstoneConversionOutput output = new RedstoneConversionOutput();

		assertTrue(output.apply(constant, on, 40));
		assertTrue(output.apply(shortPulse, on, 40));
		assertTrue(output.apply(longPulse, on, 40));
		assertFalse(output.apply(longPulse, off, 41));
		assertFalse(output.apply(longPulse, on, 41));
		assertFalse(output.expire(40));
		assertTrue(output.expire(41));
		assertEquals(0, level(output, EnumDyeColor.RED));
		assertEquals(15, level(output, EnumDyeColor.BLUE));
		assertFalse(output.expire(50));
		assertTrue(output.expire(51));
		assertEquals(0, level(output, EnumDyeColor.BLUE));
		assertEquals(15, level(output, EnumDyeColor.WHITE));
	}

	@Test
	void connectorConvertsOnlyTheSelectedChannelAndVariableAtTheMountingFace()
	{
		World world = mock(World.class);
		BlockPos pos = new BlockPos(2, 64, 2);
		EnumFacing facing = EnumFacing.DOWN;
		BlockPos support = pos.offset(facing);
		RecordingDevice device = new RecordingDevice();
		when(world.isBlockLoaded(pos)).thenReturn(true);
		when(world.isBlockLoaded(support)).thenReturn(true);
		when(world.getTileEntity(support)).thenReturn(device);
		assertNotNull(Blocks.STONE);
		IBlockState state = Blocks.STONE.getDefaultState();
		when(world.getBlockState(pos)).thenReturn(state);

		TileEntityDataRedstoneConnector connector = new TileEntityDataRedstoneConnector();
		connector.setWorld(world);
		connector.setPos(pos);
		connector.setFacing(facing);
		connector.rule.setColor(EnumDyeColor.RED);
		connector.rule.setVariable('z');

		connector.getNetwork().channelValues[EnumDyeColor.BLUE.getMetadata()] = 15;
		connector.onChange();
		assertNull(device.received);
		connector.getNetwork().channelValues[EnumDyeColor.RED.getMetadata()] = 8;
		connector.onChange();
		assertEquals(new DataTypeBoolean(true), device.received.get('z'));
		assertEquals(facing.getOpposite(), device.side);

		connector.redstoneToData = false;
		connector.getNetwork().updateValues();
		connector.onPacketReceive(new DataPacket().with('a', new DataTypeBoolean(true)));
		assertEquals(0, connector.getStrongRSOutput(state, facing.getOpposite()));
		connector.onPacketReceive(new DataPacket().with('z', new DataTypeBoolean(true)));
		assertEquals(15, connector.getStrongRSOutput(state, facing.getOpposite()));
		assertEquals(0, connector.getWeakRSOutput(state, facing));
		assertEquals(0, connector.getNetwork().getPowerOutput(EnumDyeColor.RED.getMetadata()));
	}

	private static ConversionSetting rule(EnumDyeColor color, OutputStyle style)
	{
		ConversionSetting setting = new ConversionSetting();
		setting.setColor(color);
		setting.setOutputStyle(style);
		return setting;
	}

	private static int level(RedstoneConversionOutput output, EnumDyeColor color)
	{
		byte[] signals = new byte[16];
		output.contribute(signals);
		return signals[color.getMetadata()];
	}

	private static class RecordingDevice extends TileEntity implements IDataDevice
	{
		private DataPacket received;
		private EnumFacing side;

		@Override
		public void onReceive(DataPacket packet, EnumFacing side)
		{
			this.received = packet;
			this.side = side;
		}
	}
}
