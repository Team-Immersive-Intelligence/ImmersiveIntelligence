package pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock0.tileentity;

import blusunrize.immersiveengineering.api.IEEnums.SideConfig;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import org.apache.logging.log4j.LogManager;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.pabilo8.immersiveintelligence.api.crafting.FlowBatteryRecipe;
import pl.pabilo8.immersiveintelligence.api.data.DataPacket;
import pl.pabilo8.immersiveintelligence.api.data.types.DataTypeFloat;
import pl.pabilo8.immersiveintelligence.api.data.types.DataTypeInteger;
import pl.pabilo8.immersiveintelligence.api.data.types.DataTypeString;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Machines.FlowBattery;
import pl.pabilo8.immersiveintelligence.common.IILogger;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock0.multiblock.MultiblockFlowBattery;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.NBTSerialisation;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.util.MultiblockLocalFacing;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.util.MultiblockPOI;
import pl.pabilo8.immersiveintelligence.test.GameTestBasic;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Checks electrolyte isolation, power conversion and control of the Flow Battery.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 23.12.2026
 */
class TileEntityFlowBatteryTest extends GameTestBasic
{
	private static MultiblockFlowBattery previous;
	private static Fluid inert, active;
	private TileEntityFlowBattery tile;
	private World world;
	private DataPacket reply;

	@BeforeAll
	static void initialise()
	{
		if(IILogger.logger==null)
			IILogger.logger = LogManager.getLogger("flow-battery-test");
		NBTSerialisation.preInit();
		previous = MultiblockFlowBattery.INSTANCE;
		MultiblockFlowBattery structure = mock(MultiblockFlowBattery.class);
		when(structure.getSize()).thenReturn(new int[]{3, 5, 5});
		when(structure.getPointsOfInterest(any(MultiblockPOI.class))).thenReturn(new int[0]);
		when(structure.getPointsOfInterest(MultiblockPOI.REDSTONE_INPUT)).thenReturn(new int[]{14});
		when(structure.getPointOfInterest("redstone")).thenReturn(14);
		when(structure.getPointsOfInterest("energy1")).thenReturn(new int[]{60});
		when(structure.isPointOfInterest(1, "input_uncharged")).thenReturn(true);
		when(structure.isPointOfInterest(3, "output_charged")).thenReturn(true);
		when(structure.isPointOfInterest(24, "input_charged")).thenReturn(true);
		when(structure.isPointOfInterest(20, "output_uncharged")).thenReturn(true);
		when(structure.getRotation("input_uncharged")).thenReturn(MultiblockLocalFacing.CLOCKWISE_180);
		when(structure.getRotation("output_charged")).thenReturn(MultiblockLocalFacing.CLOCKWISE_180);
		when(structure.getRotation("input_charged")).thenReturn(MultiblockLocalFacing.NONE);
		when(structure.getRotation("output_uncharged")).thenReturn(MultiblockLocalFacing.NONE);
		when(structure.getRotation("data")).thenReturn(MultiblockLocalFacing.COUNTERCLOCKWISE_90);
		MultiblockFlowBattery.INSTANCE = structure;
		inert = register("ii_test_inert");
		active = register("ii_test_active");
		assertTrue(FlowBatteryRecipe.addFluid(inert, active, 85));
		assertTrue(FlowBatteryRecipe.addFluid(register("ii_test_other"), register("ii_test_other_active"), 60));
	}

	private static Fluid register(String name)
	{
		Fluid fluid = new Fluid(name, new ResourceLocation("minecraft", "blocks/water_still"),
				new ResourceLocation("minecraft", "blocks/water_flow"));
		assertTrue(FluidRegistry.registerFluid(fluid));
		return fluid;
	}

	@AfterAll
	static void restore()
	{
		MultiblockFlowBattery.INSTANCE = previous;
		FlowBatteryRecipe.removeFluid(active);
		FlowBatteryRecipe.removeFluid(FluidRegistry.getFluid("ii_test_other"));
	}

	@BeforeEach
	void setUp()
	{
		world = mock(World.class);
		when(world.getBlockState(BlockPos.ORIGIN)).thenReturn(Blocks.AIR.getDefaultState());
		when(world.isBlockLoaded(any(BlockPos.class))).thenReturn(true);
		when(world.getTotalWorldTime()).thenReturn(1L);
		tile = new TileEntityFlowBattery()
		{
			@Override
			public void sendNBTMessageClient(NBTTagCompound message)
			{
			}

			@Override
			public void sendData(DataPacket packet, EnumFacing facing, int pos)
			{
				reply = packet;
			}
		};
		tile.setWorld(world);
		tile.setPos(BlockPos.ORIGIN);
		tile.formed = true;
		tile.pos = 7;
		tile.facing = EnumFacing.NORTH;
	}

	private void command(String command, int port)
	{
		DataPacket packet = new DataPacket();
		packet.set('c', new DataTypeString(command));
		packet.set('p', new DataTypeInteger(port));
		tile.receiveData(packet, 10);
	}

	@Test
	void registersAndRemovesBothDirectionsTogether()
	{
		Fluid first = register("ii_test_flow_first");
		Fluid second = register("ii_test_flow_second");
		assertFalse(FlowBatteryRecipe.addFluid(first, first, 80));
		assertFalse(FlowBatteryRecipe.addFluid(first, second, 0));
		assertFalse(FlowBatteryRecipe.addFluid(first, second, 101));
		assertFalse(FlowBatteryRecipe.addFluid(first, active, 80));
		assertTrue(FlowBatteryRecipe.addFluid(first, second, 80));
		try
		{
			FlowBatteryRecipe charge = FlowBatteryRecipe.findRecipe(new FluidStack(first, 1));
			FlowBatteryRecipe discharge = FlowBatteryRecipe.findRecipe(new FluidStack(second, 1));
			assertTrue(charge.charge);
			assertSame(second, charge.output);
			assertFalse(discharge.charge);
			assertSame(first, discharge.output);
			assertFalse(FlowBatteryRecipe.addFluid(second, first, 75));
		} finally
		{
			FlowBatteryRecipe.removeFluid(second);
		}
		assertNull(FlowBatteryRecipe.findRecipe(new FluidStack(first, 1)));
		assertNull(FlowBatteryRecipe.findRecipe(new FluidStack(second, 1)));
	}

	@Test
	void usesConfiguredCostForBothDirections()
	{
		int originalCost = FlowBattery.chargeCost;
		try
		{
			FlowBattery.chargeCost = 1250;
			tile.tankInert.fill(new FluidStack(inert, 4), true);
			tile.energyStorage.setEnergy(2501);
			tile.onUpdate();
			assertEquals(2, tile.tankActive.getFluidAmount());
			assertEquals(1, tile.energyStorage.getEnergyStored());
			command("set_all_output", 0);
			tile.onUpdate();
			assertEquals(2125, tile.energyStorage.getEnergyStored());
			assertEquals(4, tile.tankInert.getFluidAmount());
		} finally
		{
			FlowBattery.chargeCost = originalCost;
		}
	}

	@Test
	void acceptsOnlyOnePairUntilBothTanksAreEmpty()
	{
		FluidStack other = FluidRegistry.getFluidStack("ii_test_other_active", 5);
		assertEquals(0, tile.tankInert.fill(new FluidStack(active, 5), true));
		assertEquals(0, tile.tankActive.fill(new FluidStack(FluidRegistry.WATER, 5), true));
		assertEquals(5, tile.tankInert.fill(new FluidStack(inert, 5), true));
		assertEquals(0, tile.tankActive.fill(other, true));
		assertEquals(5, tile.tankActive.fill(new FluidStack(active, 5), true));
		tile.tankInert.drain(5, true);
		assertEquals(0, tile.tankInert.fill(FluidRegistry.getFluidStack("ii_test_other", 5), true));
		tile.tankActive.drain(5, true);
		assertEquals(5, tile.tankActive.fill(other, true));
	}

	@Test
	void convertsWholeMillibucketsAndHonoursRedstone()
	{
		tile.tankInert.fill(new FluidStack(inert, 5), true);
		tile.energyStorage.setEnergy(3001);
		when(world.isBlockPowered(any(BlockPos.class))).thenReturn(true);
		tile.onUpdate();
		assertEquals(3001, tile.energyStorage.getEnergyStored());
		when(world.isBlockPowered(any(BlockPos.class))).thenReturn(false);
		tile.onUpdate();
		assertEquals(1, tile.energyStorage.getEnergyStored());
		assertEquals(3, tile.tankActive.getFluidAmount());
		command("set_all_output", 0);
		tile.onUpdate();
		assertEquals(2551, tile.energyStorage.getEnergyStored());
		assertEquals(5, tile.tankInert.getFluidAmount());
		assertEquals(0, tile.tankActive.getFluidAmount());
	}

	@Test
	void fullDestinationDoesNotConsumeEnergyOrFluid()
	{
		tile.tankInert.fill(new FluidStack(inert, 5), true);
		tile.tankActive.fill(new FluidStack(active, tile.tankActive.getCapacity()), true);
		tile.energyStorage.setEnergy(3000);
		tile.onUpdate();
		assertEquals(3000, tile.energyStorage.getEnergyStored());
		assertEquals(5, tile.tankInert.getFluidAmount());
	}

	@Test
	void mirrorsTheDataConnectionAndKeepsFluidPortsOnTheOuterFaces()
	{
		for(EnumFacing facing : EnumFacing.HORIZONTALS)
			for(boolean mirrored : new boolean[]{false, true})
			{
				tile.facing = facing;
				tile.mirrored = mirrored;
				assertEquals(mirrored?facing.rotateY(): facing.rotateYCCW(), tile.getDirection("data"));
				assertSame(tile.tankInert, tile.getFluidTanks(1, facing.getOpposite())[0]);
				assertSame(tile.tankActive, tile.getFluidTanks(3, facing.getOpposite())[0]);
				assertSame(tile.tankActive, tile.getFluidTanks(24, facing)[0]);
				assertSame(tile.tankInert, tile.getFluidTanks(20, facing)[0]);
				assertEquals(0, tile.getFluidTanks(20, facing.getOpposite()).length);
			}
	}

	@Test
	void mixedPortsDoNotCycleAtIdle()
	{
		command("set_output", 1);
		tile.tankInert.fill(new FluidStack(inert, 5), true);
		int midpoint = tile.energyStorage.getMaxEnergyStored()/2;
		tile.energyStorage.setEnergy(midpoint+1000);
		tile.onUpdate();
		assertEquals(1, tile.tankActive.getFluidAmount());
		tile.onUpdate();
		assertEquals(midpoint, tile.energyStorage.getEnergyStored());
		tile.energyStorage.extractEnergy(900, false);
		tile.onUpdate();
		assertEquals(midpoint-50, tile.energyStorage.getEnergyStored());
		assertEquals(5, tile.tankInert.getFluidAmount());
	}

	@Test
	void cachedRoofConnectionFollowsPortChanges()
	{
		TileEntityFlowBattery port = new TileEntityFlowBattery()
		{
			@Override
			public TileEntityFlowBattery master()
			{
				return tile;
			}
		};
		port.setWorld(world);
		port.pos = 60;
		port.formed = true;
		assertNull(port.getCapabilityWrapper(EnumFacing.WEST));
		IEnergyStorage connection = port.getCapabilityWrapper(EnumFacing.UP);
		assertTrue(connection.canReceive());
		assertFalse(connection.canExtract());
		assertEquals(1000, connection.receiveEnergy(1000, false));
		command("set_output", 1);
		assertFalse(connection.canReceive());
		assertTrue(connection.canExtract());
		assertEquals(0, connection.receiveEnergy(1000, false));
		assertEquals(500, connection.extractEnergy(500, false));
		command("set_none", 1);
		assertFalse(connection.canExtract());
		assertEquals(0, connection.extractEnergy(500, false));
		assertEquals(500, tile.energyStorage.getEnergyStored());
	}

	@Test
	void ignoresClientTileData()
	{
		NBTTagCompound message = new NBTTagCompound();
		message.setInteger("ifluxEnergy", 10000);
		message.setIntArray("ports", new int[0]);
		tile.receiveMessageFromClient(message);
		assertEquals(0, tile.energyStorage.getEnergyStored());
		assertEquals(4, tile.ports.length);
	}

	@Test
	void savesPortModesAndAnswersBothQueryFormats()
	{
		command("set_all_none", 0);
		command("set_input", 0);
		command("set_output", 5);
		command("set_output", 1);
		assertEquals(SideConfig.NONE, tile.getPort(3));
		command("get_port_config1", 0);
		assertEquals("output", reply.get('c').toString());
		tile.tankInert.fill(new FluidStack(inert, 4), true);
		DataPacket request = new DataPacket();
		request.set('c', new DataTypeString("callback"));
		request.set('a', new DataTypeString("get_ratio"));
		request.set('b', new DataTypeString("get_fluid_inert"));
		tile.receiveData(request, 10);
		assertEquals(0.85f, ((DataTypeFloat)reply.get('a')).value);
		assertEquals(4, ((DataTypeInteger)reply.get('b')).value);

		NBTTagCompound saved = new NBTTagCompound();
		tile.writeCustomNBT(saved, false);
		TileEntityFlowBattery copy = new TileEntityFlowBattery();
		copy.readCustomNBT(saved, false);
		assertArrayEquals(tile.ports, copy.ports);
		assertEquals(4, copy.tankInert.getFluidAmount());
	}
}
