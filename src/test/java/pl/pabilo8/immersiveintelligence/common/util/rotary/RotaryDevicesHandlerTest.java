package pl.pabilo8.immersiveintelligence.common.util.rotary;

import blusunrize.immersiveengineering.api.energy.IRotationAcceptor;
import blusunrize.immersiveengineering.api.energy.wires.ImmersiveNetHandler;
import blusunrize.immersiveengineering.api.energy.wires.ImmersiveNetHandler.Connection;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraftforge.common.capabilities.Capability;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.pabilo8.immersiveintelligence.api.rotary.IIRotaryUtils;
import pl.pabilo8.immersiveintelligence.api.rotary.IRotaryConnector;
import pl.pabilo8.immersiveintelligence.api.rotary.IRotaryConnector.BeltStatus;
import pl.pabilo8.immersiveintelligence.api.rotary.belt.MotorBeltNetwork;
import pl.pabilo8.immersiveintelligence.api.rotary.belt.MotorBeltType;
import pl.pabilo8.immersiveintelligence.api.rotary.capability.CapabilityRotaryEnergy;
import pl.pabilo8.immersiveintelligence.api.rotary.capability.IRotaryEnergy;
import pl.pabilo8.immersiveintelligence.api.rotary.capability.RotaryStorage;
import pl.pabilo8.immersiveintelligence.api.rotary.value.RotaryLimits;
import pl.pabilo8.immersiveintelligence.api.rotary.value.RotaryManager;
import pl.pabilo8.immersiveintelligence.api.rotary.value.RotaryPower;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.MechanicalDevices;
import pl.pabilo8.immersiveintelligence.common.IILogger;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.wooden_multiblock.multiblock.MultiblockSawmill;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.wooden_multiblock.tileentity.TileEntitySawmill;
import pl.pabilo8.immersiveintelligence.common.block.rotary_device.tileentity.*;
import pl.pabilo8.immersiveintelligence.common.util.RotaryConnections;
import pl.pabilo8.immersiveintelligence.common.util.block.BlockIITileProvider;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.NBTSerialisation;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT.SyncEvents;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.util.MultiblockLocalFacing;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.util.MultiblockPOI;
import pl.pabilo8.immersiveintelligence.common.util.tile.TileEntityIIBase;
import pl.pabilo8.immersiveintelligence.test.GameTestBasic;

import javax.annotation.Nullable;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

import static net.minecraft.block.Block.FULL_BLOCK_AABB;
import static net.minecraft.util.EnumFacing.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Checks rotary transfer and overload at loaded ports.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 08.12.2026
 */
class RotaryDevicesHandlerTest extends GameTestBasic
{
	private static final int DIMENSION = 93;
	private final List<TestRotaryDevice> nodes = new ArrayList<>();
	private final List<TileEntityWheelBase> wheels = new ArrayList<>();
	private final Map<BlockPos, TileEntity> tiles = new HashMap<>();
	private final Set<BlockPos> unloaded = new HashSet<>();
	private World world;
	private long tick;
	private Capability<IRotaryEnergy> previousCapability;
	private Logger previousLogger;

	//--- Setup ---//

	@BeforeEach
	@SuppressWarnings("unchecked")
	void setUp() throws ReflectiveOperationException
	{
		previousLogger = IILogger.logger;
		IILogger.logger = LogManager.getLogger("immersiveintelligence-test");
		previousCapability = CapabilityRotaryEnergy.ROTARY_ENERGY;
		Capability<IRotaryEnergy> capability = mock(Capability.class);
		when(capability.cast(any())).thenAnswer(call -> call.getArgument(0));
		CapabilityRotaryEnergy.ROTARY_ENERGY = capability;
		world = mock(World.class);
		when(world.getTotalWorldTime()).thenAnswer(call -> tick);
		java.lang.reflect.Field provider = World.class.getField("provider");
		provider.setAccessible(true);
		provider.set(world, mock(WorldProvider.class));
		when(world.provider.getDimension()).thenReturn(DIMENSION);
		when(world.getTileEntity(any(BlockPos.class))).thenAnswer(call -> tiles.get(call.getArgument(0)));
		when(world.isBlockLoaded(any(BlockPos.class))).thenAnswer(call -> !unloaded.contains(call.getArgument(0)));
		ImmersiveNetHandler.INSTANCE.directConnections.put(DIMENSION, new ConcurrentHashMap<>());
	}

	@AfterEach
	void tearDown()
	{
		IILogger.logger = previousLogger;
		CapabilityRotaryEnergy.ROTARY_ENERGY = previousCapability;
		RotaryConnections.unload(world);
		ImmersiveNetHandler.INSTANCE.directConnections.remove(DIMENSION);
	}

	//--- Transfer ---//

	@Test
	void mergesRunningInputsAndSplitsBetweenConnectedLoads()
	{
		TestRotaryDevice fast = node(-1, 0).source(80, 16, EAST);
		TestRotaryDevice slow = node(0, -1).source(40, 8, SOUTH);
		TestRotaryDevice junction = node(0, 0).input(WEST, NORTH).output(EAST, SOUTH, UP);
		TestRotaryDevice idle = node(0, 1).input(NORTH);
		TestRotaryDevice sink = node(1, 0).input(WEST);
		resolve(3);
		assertPower(junction.received, 40, 24);
		assertPower(RotaryConnections.getPortPower(world, junction.getPos(), WEST), 80, 16);
		assertPower(RotaryConnections.getPortPower(world, junction.getPos(), EAST), 40, 12);
		assertSame(RotaryPower.STOPPED, RotaryConnections.getPortPower(world, junction.getPos(), UP));
		assertPower(idle.received, 40, 12);
		assertPower(sink.received, 40, 12);

		slow.source = RotaryPower.STOPPED;
		Collections.reverse(nodes);
		resolve(3);
		assertPower(sink.received, 80, 8);

		unloaded.add(idle.getPos());
		RotaryConnections.invalidate(world, idle.getPos());
		resolve(2);
		assertPower(sink.received, 80, 16);

		unloaded.add(fast.getPos());
		RotaryConnections.invalidate(world);
		resolve(2);
		assertSame(RotaryPower.STOPPED, sink.received);
		unloaded.clear();
		RotaryConnections.invalidate(world);
		resolve(3);
		assertPower(sink.received, 80, 8);

		junction.output(EAST, UP);
		RotaryConnections.invalidate(world, junction.getPos());
		resolve();
		assertSame(RotaryPower.STOPPED, idle.received);
	}

	@Test
	void retainsTheInputReadingAtABidirectionalPort()
	{
		node(0, -1).source(80, 16, SOUTH);
		TestRotaryDevice device = node(0, 0).source(40, 8, NORTH).input(NORTH);
		resolve(2);
		assertPower(RotaryConnections.getPortPower(world, device.getPos(), NORTH), 80, 16);
	}

	@Test
	void rejoinsTwoBranchesWithoutDuplicatingTorque()
	{
		node(-1, 0).source(80, 16, EAST);
		node(0, 0).input(WEST).output(NORTH, SOUTH);
		TestRotaryDevice upper = node(0, -1).input(SOUTH).output(EAST);
		TestRotaryDevice lower = node(0, 1).input(NORTH).output(EAST);
		node(1, -1).input(WEST).output(SOUTH);
		node(1, 1).input(WEST).output(NORTH);
		node(1, 0).input(NORTH, SOUTH).output(EAST);
		TestRotaryDevice sink = node(2, 0).input(WEST);
		resolve(6);
		assertPower(upper.received, 80, 8);
		assertPower(lower.received, 80, 8);
		assertPower(sink.received, 80, 16);
	}

	@Test
	void disablesFeedbackWithoutBlockingAnIndependentInput()
	{
		node(-1, 0).source(80, 16, EAST);
		node(0, 0).input(WEST, SOUTH).output(EAST);
		node(1, 0).input(WEST).output(SOUTH, EAST);
		node(1, 1).input(NORTH).output(WEST);
		node(0, 1).input(EAST).output(NORTH);
		node(2, -1).source(40, 8, SOUTH);
		TestRotaryDevice sink = node(2, 0).input(WEST, NORTH);
		resolve(6);
		assertPower(sink.received, 40, 8);
	}

	@Test
	void closingALiveLoopDropsThePreviouslyPublishedShares()
	{
		TestRotaryDevice source = node(-1, 0).source(80, 16, EAST);
		node(0, 0).input(WEST, SOUTH).output(EAST);
		node(1, 0).input(WEST).output(SOUTH, EAST);
		node(1, 1).input(NORTH).output(WEST);
		TestRotaryDevice returnPort = node(0, 1).input(EAST);
		TestRotaryDevice sink = node(2, 0).input(WEST);
		resolve(5);
		assertPower(sink.received, 80, 8);

		source.source = RotaryPower.STOPPED;
		returnPort.output(NORTH);
		RotaryConnections.invalidate(world, returnPort.getPos());
		Collections.reverse(nodes);
		resolve();
		assertSame(RotaryPower.STOPPED, sink.received);
		resolve(5);
		assertSame(RotaryPower.STOPPED, sink.received);
	}

	@Test
	void propagatesOneStagePerTickInEitherTileOrder()
	{
		for(boolean reverse : new boolean[]{false, true})
		{
			nodes.clear();
			tiles.clear();
			TestRotaryDevice source = node(-1, 0).source(80, 16, EAST);
			TestRotaryDevice relay = node(0, 0).input(WEST).output(EAST);
			TestRotaryDevice sink = node(1, 0).input(WEST);
			if(reverse)
				Collections.reverse(nodes);

			resolve();
			assertSame(RotaryPower.STOPPED, relay.received);
			resolve();
			assertPower(relay.received, 80, 16);
			assertSame(RotaryPower.STOPPED, sink.received);
			resolve();
			assertPower(sink.received, 80, 16);

			source.source = RotaryPower.STOPPED;
			resolve(2);
			assertPower(sink.received, 80, 16);
			resolve();
			assertSame(RotaryPower.STOPPED, sink.received);
		}
	}

	@Test
	void doesNotDeliverAPublishedShareToAReplacement()
	{
		node(-1, 0).source(80, 16, EAST);
		node(0, 0).input(WEST);
		resolve();

		TestRotaryDevice replacement = node(0, 0).input(WEST);
		Collections.reverse(nodes);
		resolve();
		assertSame(RotaryPower.STOPPED, replacement.received);
		resolve();
		assertPower(replacement.received, 80, 16);
	}

	//--- Axles ---//

	@Test
	void exposesOnlyOppositeAxlePorts()
	{
		TileEntityAxleBase axle = new TileEntityAxleAluminium();
		for(EnumFacing facing : VALUES)
		{
			axle.setFacing(facing);
			AxisAlignedBB bounds = axle.getBoundingBox();
			assertEquals(facing.getAxis()==Axis.X?1: .375, bounds.maxX-bounds.minX);
			assertEquals(facing.getAxis()==Axis.Y?1: .375, bounds.maxY-bounds.minY);
			assertEquals(facing.getAxis()==Axis.Z?1: .375, bounds.maxZ-bounds.minZ);
			RotaryStorage storage = axle.rotary.getStorage();
			assertSame(storage, RotaryConnections.getPort(axle, facing, false));
			assertSame(storage, RotaryConnections.getPort(axle, facing.getOpposite(), true));
			assertNull(RotaryConnections.getPort(axle, facing, true));
			assertNull(RotaryConnections.getPort(axle, facing.getOpposite(), false));
			for(EnumFacing side : VALUES)
			{
				boolean aligned = side.getAxis()==facing.getAxis();
				assertEquals(aligned, axle.hasCapability(CapabilityRotaryEnergy.ROTARY_ENERGY, side));
				assertSame(aligned?storage: null, RotaryConnections.getRotaryCapability(axle, side));
			}
		}
		assertPower(axle.rotary.getStorage().transmitRotaryPower(RotaryPower.of(80, 16)), 80, 16*(1-MechanicalDevices.aluminiumAxleTorqueLoss));
	}

	@Test
	void losesTorqueOncePerAxleAndStopsAfterDisconnection()
	{
		node(-1, 0).source(80, 16, EAST);
		TestRotaryDevice sink = node(2, 0).input(WEST);
		TileEntityAxleWooden wood = new TileEntityAxleWooden()
		{
			@Override
			public void updateTileForEvent(SyncEvents event)
			{
			}
		};
		TileEntityAxleSteel steel = new TileEntityAxleSteel()
		{
			@Override
			public void updateTileForEvent(SyncEvents event)
			{
			}
		};
		wood.setPos(BlockPos.ORIGIN);
		steel.setPos(BlockPos.ORIGIN.east());
		for(TileEntityAxleBase axle : Arrays.asList(wood, steel))
		{
			axle.setWorld(world);
			axle.setFacing(WEST);
			tiles.put(axle.getPos(), axle);
		}

		resolve(3, steel::update, wood::update);
		assertSame(RotaryPower.STOPPED, sink.received);
		resolve(1, steel::update, wood::update);
		assertPower(sink.received, 80, 16*(1-MechanicalDevices.woodenAxleTorqueLoss)*(1-MechanicalDevices.steelAxleTorqueLoss));

		tiles.remove(wood.getPos());
		RotaryConnections.invalidate(world);
		resolve(2, steel::update);
		assertSame(RotaryPower.STOPPED, sink.received);
	}

	//--- Axle Animation ---//

	@Test
	void sharesTheLowestAxleRotationAlongEachAxis() throws ReflectiveOperationException
	{
		useClientWorld();
		for(EnumFacing positive : Arrays.asList(EAST, UP, SOUTH))
		{
			tiles.clear();
			TileEntityAxleBase low = woodenAxle(BlockPos.ORIGIN.offset(positive.getOpposite()), positive.getOpposite());
			TileEntityAxleBase middle = new TileEntityAxleSteel();
			middle.setWorld(world);
			middle.setPos(BlockPos.ORIGIN);
			middle.setFacing(positive);
			tiles.put(middle.getPos(), middle);
			TileEntityAxleBase high = woodenAxle(BlockPos.ORIGIN.offset(positive), positive);
			low.rotary.getStorage().setRotationSpeed(90);
			middle.rotary.getStorage().setRotationSpeed(45);

			//Reverse tick order
			high.update();
			middle.update();
			low.update();
			low.update();
			middle.update();
			high.update();

			for(TileEntityAxleBase axle : Arrays.asList(low, middle, high))
			{
				assertEquals(.25f, axle.getDisplayedRotationProgress(0));
				assertEquals(.375f, axle.getDisplayedRotationProgress(.5f));
			}
		}
	}

	@Test
	void splitsAndRejoinsAxlesOnlyAcrossLoadedAlignedNeighbours() throws ReflectiveOperationException
	{
		useClientWorld();
		TileEntityAxleBase low = woodenAxle(BlockPos.ORIGIN, UP);
		TileEntityAxleBase middle = woodenAxle(BlockPos.ORIGIN.up(), NORTH);
		TileEntityAxleBase high = woodenAxle(BlockPos.ORIGIN.up(2), DOWN);
		low.rotary.getStorage().setRotationSpeed(90);
		high.rotary.getStorage().setRotationSpeed(45);

		//Perpendicular axle
		low.update();
		middle.update();
		high.update();
		assertEquals(0f, middle.getDisplayedRotationProgress(.5f));
		assertEquals(.0625f, high.getDisplayedRotationProgress(.5f));

		//Join the shaft
		middle.setFacing(DOWN);
		low.update();
		middle.update();
		high.update();
		assertEquals(.375f, high.getDisplayedRotationProgress(.5f));

		//Split the shaft
		tiles.remove(middle.getPos());
		low.update();
		high.update();
		assertEquals(.625f, low.getDisplayedRotationProgress(.5f));
		assertEquals(.5625f, high.getDisplayedRotationProgress(.5f));

		//Unloaded neighbour
		tiles.put(middle.getPos(), middle);
		unloaded.add(middle.getPos());
		clearInvocations(world);
		low.update();
		high.update();
		verify(world, never()).getTileEntity(middle.getPos());
		assertEquals(.6875f, high.getDisplayedRotationProgress(.5f));
	}

	private void useClientWorld() throws ReflectiveOperationException
	{
		java.lang.reflect.Field remote = World.class.getField("isRemote");
		remote.setAccessible(true);
		remote.setBoolean(world, true);
	}

	//--- Motor Belts ---//

	@Test
	void drivesPumpThroughAxlesPlacedFromThePumpTowardsTheWheel()
	{
		TestRotaryDevice source = node(0, -1).source(80, 32, SOUTH);
		TileEntityWheelBase driver = wheel(new TileEntityWheelIron()
		{
			@Override
			public void onChange()
			{
			}
		}, 0);
		TileEntityWheelBase driven = wheel(new TileEntityWheelIron()
		{
			@Override
			public void onChange()
			{
			}
		}, 4);
		belt(driver, driven);

		TileEntityMechanicalPump pump = new TileEntityMechanicalPump()
		{
			@Override
			public void updateTileForEvent(SyncEvents event)
			{
			}
		};
		pump.setWorld(world);
		pump.setPos(new BlockPos(4, -1, -3));
		pump.setFacing(NORTH);
		tiles.put(pump.getPos(), pump);
		TileEntityMechanicalPump upper = new TileEntityMechanicalPump();
		upper.setWorld(world);
		upper.setPos(pump.getPos().up());
		upper.dummy = true;
		tiles.put(upper.getPos(), upper);

		TileEntityAxleBase nearPump = woodenAxle(upper.getPos().south(), NORTH);
		TileEntityAxleBase nearWheel = woodenAxle(nearPump.getPos().south(), NORTH);
		resolve(4, nearPump::update, nearWheel::update, pump.rotary::update);
		assertEquals(BeltStatus.NORMAL, driven.beltStatus);
		float efficiency = 1-MechanicalDevices.woodenAxleTorqueLoss;
		assertPower(pump.rotary.getPower(), 80, 32*.95f*efficiency*efficiency);

		//Reverse the drive
		tiles.remove(upper.getPos());
		node(4, -3).source(60, 16, SOUTH);
		source.source = RotaryPower.STOPPED;
		source.output().input(SOUTH);
		RotaryConnections.invalidate(world);
		resolve(4, nearPump::update, nearWheel::update);
		assertPower(source.received, 60, 16*efficiency*efficiency*.95f);
	}

	@Test
	void usesPulleyRatioAndLosesTorqueOnceWithACustomConnector()
	{
		node(0, -1).source(80, 32, SOUTH);
		TestRotaryDevice sink = node(4, -1).input(SOUTH);
		TileEntity other = mock(TileEntity.class, withSettings().extraInterfaces(IRotaryConnector.class));
		IRotaryConnector steel = (IRotaryConnector)other;
		BlockPos pos = new BlockPos(0, 0, 0);
		when(steel.getIIWorld()).thenReturn(world);
		when(steel.getIIPos()).thenReturn(pos);
		when(steel.getFacing()).thenReturn(NORTH);
		when(steel.getConnectionAxis()).thenReturn(EnumFacing.Axis.X);
		when(steel.getRadius()).thenReturn(8f);
		when(steel.acceptsWireType(any())).thenReturn(true);
		when(steel.getNetwork()).thenReturn(new MotorBeltNetwork());
		when(steel.getRotaryStorage()).thenReturn(new RotaryStorage());
		doCallRealMethod().when(steel).receiveBeltPower(any(), any());
		tiles.put(pos, other);
		TileEntityWheelBase iron = wheel(new TileEntityWheelIron()
		{
			@Override
			public void onChange()
			{
			}
		}, 4);
		MotorBeltType material = belt(steel, iron);
		resolve(2);
		assertPower(sink.received, 80*4f/3, 32*3f/4*0.95f);
		assertEquals(80d, steel.getNetwork().getNetworkSpeed());
		assertTrue(iron.acceptsWireType(material));
		for(int i = 0; i < 3; i++)
		{
			RotaryConnections.invalidate(world);
			resolve();
			assertPower(sink.received, 80*4f/3, 22.8f);
		}
		when(material.getBeltCategory()).thenReturn(IIRotaryUtils.TRACK_CATEGORY);
		RotaryConnections.invalidate(world);
		resolve();
		assertSame(RotaryPower.STOPPED, sink.received);
		assertEquals(BeltStatus.INCOMPATIBLE, iron.beltStatus);
	}

	@Test
	void unbeltedWheelTurnsWithoutReducingPowerToOtherOutputs()
	{
		TestRotaryDevice source = node(0, -1).source(80, 32, SOUTH, EAST);
		TestRotaryDevice sink = node(1, -1).input(WEST);
		TileEntityWheelBase iron = wheel(new TileEntityWheelIron()
		{
			@Override
			public void onChange()
			{
			}
		}, 0);

		resolve(2);
		assertEquals(80d, iron.getOutputSpeed());
		assertPower(sink.received, 80, 32);

		source.source = RotaryPower.STOPPED;
		resolve(2);
		assertEquals(0d, iron.getOutputSpeed());
	}

	@Test
	void overloadedBeltTransmitsPowerUntilItSnapsOnce()
	{
		TestRotaryDevice source = node(0, -1).source(80, 40, SOUTH);
		TestRotaryDevice sink = node(4, -1).input(SOUTH);
		int[] snaps = {0};
		TileEntityWheelBase iron = wheel(new TileEntityWheelIron()
		{
			@Override
			public void onChange()
			{
			}

			@Override
			public void snapBelt(Connection connection)
			{
				snaps[0]++;
				ImmersiveNetHandler.INSTANCE.directConnections.get(DIMENSION).clear();
				RotaryConnections.invalidate(world);
			}
		}, 0);
		TileEntityWheelBase steel = wheel(new TileEntityWheelSteel()
		{
			@Override
			public void onChange()
			{
			}
		}, 4);
		belt(iron, steel);
		resolve(79);
		assertEquals(0, snaps[0]);
		assertEquals(BeltStatus.OVERLOAD, iron.beltStatus);
		assertEquals(BeltStatus.OVERLOAD, steel.beltStatus);
		assertEquals(80d, iron.getOutputSpeed());
		assertEquals(60d, steel.getOutputSpeed());
		assertPower(sink.received, 60, 40*4f/3*0.95f);

		source.source = RotaryPower.of(80, 30);
		resolve(2);
		assertPower(sink.received, 60, 38);

		source.source = RotaryPower.of(80, 40);
		resolve(80);
		assertEquals(0, snaps[0]);
		resolve();
		assertEquals(1, snaps[0]);
		assertPower(sink.received, 60, 40*4f/3*0.95f);
		resolve();
		assertEquals(1, snaps[0]);
		assertSame(RotaryPower.STOPPED, sink.received);
		assertEquals(80d, iron.getOutputSpeed());
		assertEquals(0d, steel.getOutputSpeed());
		assertEquals(BeltStatus.NORMAL, iron.beltStatus);
	}

	@Test
	void reportsOpposingDriversUntilOnePortIsReconfigured()
	{
		node(0, -1).source(80, 16, SOUTH);
		TestRotaryDevice other = node(4, -1).source(40, 8, SOUTH);
		TileEntityWheelBase first = wheel(new TileEntityWheelIron()
		{
			@Override
			public void onChange()
			{
			}
		}, 0);
		TileEntityWheelBase second = wheel(new TileEntityWheelIron()
		{
			@Override
			public void onChange()
			{
			}
		}, 4);
		belt(first, second);
		resolve();
		assertEquals(BeltStatus.CONFLICT, first.beltStatus);
		assertEquals(BeltStatus.CONFLICT, second.beltStatus);

		other.source = RotaryPower.STOPPED;
		other.output().input(SOUTH);
		RotaryConnections.invalidate(world, other.getPos());
		resolve(2);
		assertEquals(BeltStatus.NORMAL, second.beltStatus);
		assertPower(other.received, 80, 15.2f);
	}

	//--- Machine Readings ---//

	@Test
	void pumpReceivesPowerThroughTheUpperPartUsingTheBaseFacing()
	{
		TileEntityMechanicalPump pump = new TileEntityMechanicalPump()
		{
			@Override
			public void updateTileForEvent(SyncEvents event)
			{
			}
		};
		pump.setWorld(world);
		pump.setPos(BlockPos.ORIGIN);
		pump.setFacing(EAST);
		tiles.put(pump.getPos(), pump);

		TileEntityMechanicalPump upper = new TileEntityMechanicalPump();
		upper.setWorld(world);
		upper.setPos(pump.getPos().up());
		upper.dummy = true;
		tiles.put(upper.getPos(), upper);

		TestRotaryDevice source = new TestRotaryDevice().source(80, 16, EAST);
		source.setWorld(world);
		source.setPos(upper.getPos().west());
		tiles.put(source.getPos(), source);
		source.updateRotary();
		tick++;
		pump.rotary.update();

		Capability<IRotaryEnergy> capability = CapabilityRotaryEnergy.ROTARY_ENERGY;
		assertPower(pump.rotary.getPower(), 80, 16);
		assertEquals(1f, pump.rotary.getWorkRate());
		assertSame(pump.rotary.getStorage(), upper.getCapability(capability, WEST));
		assertNull(upper.getCapability(capability, SOUTH));
		assertNull(pump.getCapability(capability, WEST));
	}

	@Test
	void sawmillExposesRotaryPowerAtItsInputFace()
	{
		MultiblockSawmill original = MultiblockSawmill.INSTANCE;
		MultiblockSawmill structure = mock(MultiblockSawmill.class);
		when(structure.getSize()).thenReturn(new int[]{3, 3, 3});
		when(structure.getPointsOfInterest(MultiblockPOI.ROTARY_INPUT)).thenReturn(new int[]{6});
		when(structure.getRotation("rotary_input")).thenReturn(MultiblockLocalFacing.CLOCKWISE_180);
		MultiblockSawmill.INSTANCE = structure;
		try
		{
			TileEntitySawmill master = new TileEntitySawmill();
			TileEntitySawmill port = spy(new TileEntitySawmill());
			master.formed = port.formed = true;
			port.pos = 6;
			port.facing = NORTH;
			doReturn(master).when(port).master();

			Capability<IRotaryEnergy> capability = CapabilityRotaryEnergy.ROTARY_ENERGY;
			assertTrue(port.hasCapability(capability, NORTH));
			assertSame(master.rotary.getStorage(), port.getCapability(capability, NORTH));
			assertNull(port.getCapability(capability, SOUTH));
			port.pos = 0;
			assertFalse(port.hasCapability(capability, NORTH));
			assertNull(port.getCapability(capability, NORTH));
		} finally
		{
			MultiblockSawmill.INSTANCE = original;
		}
	}

	@Test
	void transmissionRejectsTheWrongSideAndExpiresOldIERotation()
	{
		TileEntityTransmissionBox box = new TileEntityTransmissionBox();
		box.setWorld(world);
		box.setPos(BlockPos.ORIGIN);
		box.setFacing(NORTH);
		TileEntity source = new TileEntity()
		{
		};
		source.setWorld(world);
		source.setPos(BlockPos.ORIGIN.north());
		tiles.put(source.getPos(), source);
		when(world.getTotalWorldTime()).thenReturn(1L);

		box.inputRotation(1, NORTH);
		assertSame(RotaryPower.STOPPED, box.rotary.getStorage().transmitRotaryPower(RotaryPower.STOPPED));
		box.inputRotation(1, SOUTH);
		assertSame(RotaryPower.STOPPED, box.rotary.getStorage().transmitRotaryPower(RotaryPower.STOPPED));
		when(world.getTotalWorldTime()).thenReturn(2L);
		RotaryPower input = box.rotary.getStorage().transmitRotaryPower(RotaryPower.STOPPED);
		assertEquals(1, IIRotaryUtils.IIToIE(input.speed*input.torque), .0001);

		when(world.getTotalWorldTime()).thenReturn(3L);
		assertSame(RotaryPower.STOPPED, box.rotary.getStorage().transmitRotaryPower(RotaryPower.STOPPED));
	}

	@Test
	void transmissionBridgesRotaryAndExternalDevices()
	{
		TestRotaryDevice source = node(0, -1).source(80, 16, SOUTH);
		TileEntityTransmissionBox box = new TileEntityTransmissionBox()
		{
			@Override
			public void updateTileForEvent(SyncEvents event)
			{
			}
		};
		box.setWorld(world);
		box.setPos(BlockPos.ORIGIN);
		tiles.put(box.getPos(), box);

		resolve(2, box::update);
		assertPower(box.rotary.getPower(), 80, 16);
		assertPower(RotaryConnections.getPortPower(world, box.getPos(), SOUTH), 80, 16);

		TileEntity acceptor = mock(TileEntity.class, withSettings().extraInterfaces(IRotationAcceptor.class));
		tiles.put(box.getPos().south(), acceptor);
		resolve(1, box::update);
		verify((IRotationAcceptor)acceptor).inputRotation(IIRotaryUtils.IIToIE(80*16), SOUTH);
		assertPower(RotaryConnections.getPortPower(world, box.getPos(), SOUTH), 80, 16);

		//Replace the rotary source with a registered external adapter
		TileEntity external = mock(TileEntity.class);
		nodes.remove(source);
		tiles.put(source.getPos(), external);
		Predicate<TileEntity> isExternal = tile -> tile==external;
		IIRotaryUtils.TORQUE_TILES.put(isExternal, (device, tile) -> device.sampleExternalPower(RotaryPower.of(40, 8)));
		try
		{
			resolve(1, box::update);
			assertPower(box.rotary.getPower(), 40, 8);
			verify((IRotationAcceptor)acceptor).inputRotation(IIRotaryUtils.IIToIE(40*8), SOUTH);
		} finally
		{
			IIRotaryUtils.TORQUE_TILES.remove(isExternal);
		}
	}

	@Test
	void syncsRotaryReadingsWithoutAcceptingClientEdits()
	{
		NBTSerialisation.preInit();
		TileEntityGearbox gearbox = new TileEntityGearbox();
		TileEntityGearbox clientGearbox = new TileEntityGearbox();
		gearbox.rotary.getStorage().receiveRotaryPower(RotaryPower.of(80, 16), RotaryPower.of(40, 32));
		syncRotaryReading(gearbox, gearbox.rotary.getStorage(), clientGearbox, clientGearbox.rotary.getStorage(), "rotation");
		assertPower(RotaryPower.output(clientGearbox.rotary.getStorage()), 40, 32);

		TileEntityTransmissionBox box = new TileEntityTransmissionBox();
		TileEntityTransmissionBox clientBox = new TileEntityTransmissionBox();
		RotaryPower.of(80, 16).applyTo(box.rotary.getStorage());
		syncRotaryReading(box, box.rotary.getStorage(), clientBox, clientBox.rotary.getStorage(), "energy");

		TileEntityAxleSteel axle = new TileEntityAxleSteel();
		TileEntityAxleSteel clientAxle = new TileEntityAxleSteel();
		RotaryPower.of(80, 16).applyTo(axle.rotary.getStorage());
		syncRotaryReading(axle, axle.rotary.getStorage(), clientAxle, clientAxle.rotary.getStorage(), "rotary");

		TileEntityMechanicalPump pump = new TileEntityMechanicalPump();
		TileEntityMechanicalPump clientPump = new TileEntityMechanicalPump();
		RotaryPower.of(80, 16).applyTo(pump.rotary.getStorage());
		syncRotaryReading(pump, pump.rotary.getStorage(), clientPump, clientPump.rotary.getStorage(), "rotation");
		RotaryLimits limits = pump.rotary.getLimits();
		assertNotNull(limits);
		assertArrayEquals(limits.toArray(), pump.rotary.serializeNBT().getIntArray("ratings"));
		RotaryStorage original = clientPump.rotary.getStorage();
		NBTTagCompound legacy = new NBTTagCompound();
		legacy.setTag("rotation", new RotaryStorage(20, 40).serializeNBT());
		clientPump.readCustomNBT(legacy, false);
		assertSame(original, clientPump.rotary.getStorage());
		assertPower(clientPump.rotary.getPower(), 40, 20);
	}

	@Test
	void includesMachineBoundariesAndResetsTheWarning()
	{
		RotaryLimits limits = new RotaryLimits(10, 20, 160, 4, 6, 140);
		RotaryStorage input = new RotaryStorage(4, 10);
		assertEquals(1f/3, limits.workRate(input), .0001f);
		input.setTorque(140);
		input.setRotationSpeed(160);
		assertEquals(1, limits.workRate(input));

		TestRotaryDevice machine = node(0, 0);
		TestRotaryDevice source = node(0, -1).source(161, 8, SOUTH);
		List<Vec3d> sparks = new ArrayList<>();
		RotaryManager readings = new RotaryManager(machine, machine::getPos, () -> NORTH, () -> limits, () -> {
		})
		{
			@Override
			protected void emitSpark(World world, Vec3d position)
			{
				sparks.add(position);
			}
		};
		Vec3d sparkPosition = new Vec3d(2.5, 1, 0);
		readings.setSparkPosition(sparkPosition);
		machine.capability = readings.getStorage();
		machine.input(NORTH);
		source.updateRotary();
		assertFalse(readings.update());

		for(int tick = 1; tick < 120; tick++)
		{
			this.tick = tick;
			if(tick==119)
				source.source = RotaryPower.of(160, 8);
			source.updateRotary();
			assertTrue(readings.update());
			assertEquals(tick/2, sparks.size());
		}
		assertEquals(Collections.singleton(sparkPosition), new HashSet<>(sparks));
		verify(world, never()).createExplosion(any(), anyDouble(), anyDouble(), anyDouble(), anyFloat(), anyBoolean());

		tick = 120;
		source.source = RotaryPower.of(160, 141);
		source.updateRotary();
		assertFalse(readings.update());
		assertEquals(59, sparks.size());
		for(int tick = 121; tick < 240; tick++)
		{
			this.tick = tick;
			source.updateRotary();
			assertTrue(readings.update());
		}
		verify(world, never()).createExplosion(any(), anyDouble(), anyDouble(), anyDouble(), anyFloat(), anyBoolean());
		tick = 240;
		source.updateRotary();
		assertTrue(readings.update());
		verify(world, times(1)).createExplosion(any(), anyDouble(), anyDouble(), anyDouble(), anyFloat(), anyBoolean());
		tick = 241;
		assertTrue(readings.update());
		verify(world, times(1)).createExplosion(any(), anyDouble(), anyDouble(), anyDouble(), anyFloat(), anyBoolean());
	}

	//--- Block Bounds ---//

	@Test
	void keepsRotaryBlockShapes()
	{
		BlockPos pos = BlockPos.ORIGIN;
		BlockIITileProvider<?> block = mock(BlockIITileProvider.class);
		IBlockState state = mock(IBlockState.class);
		when(state.getBlock()).thenReturn(block);
		when(world.getBlockState(pos)).thenReturn(state);
		when(block.getBoundingBox(state, world, pos)).thenCallRealMethod();

		for(TileEntityWheelBase wheel : new TileEntityWheelBase[]{new TileEntityWheelIron(), new TileEntityWheelSteel()})
		{
			tiles.put(pos, wheel);
			double min = wheel instanceof TileEntityWheelIron?.125: 0;
			double max = 1-min;
			for(EnumFacing facing : EnumFacing.values())
			{
				wheel.setFacing(facing);
				AxisAlignedBB expected = switch(facing)
				{
					case NORTH -> new AxisAlignedBB(min, min, 0, max, max, .625);
					case SOUTH -> new AxisAlignedBB(min, min, .375, max, max, 1);
					case EAST -> new AxisAlignedBB(.375, min, min, 1, max, max);
					case WEST -> new AxisAlignedBB(0, min, min, .625, max, max);
					case UP, DOWN -> FULL_BLOCK_AABB;
				};
				assertEquals(expected, block.getBoundingBox(state, world, pos), facing.toString());
			}
		}

		TileEntityMechanicalPump pump = new TileEntityMechanicalPump();
		tiles.put(pos, pump);
		assertEquals(FULL_BLOCK_AABB, block.getBoundingBox(state, world, pos));
		pump.dummy = true;
		assertEquals(new AxisAlignedBB(.1875, 0, .1875, .8125, 1, .8125), block.getBoundingBox(state, world, pos));
	}

	//--- Fixtures ---//

	private void resolve()
	{
		resolve(1);
	}

	private void resolve(int ticks, Runnable... machines)
	{
		for(int i = 0; i < ticks; i++)
		{
			tick++;
			for(TestRotaryDevice node : nodes)
				if(tiles.get(node.getPos())==node&&!unloaded.contains(node.getPos()))
					node.updateRotary();
			for(Runnable machine : machines)
				machine.run();
			for(TileEntityWheelBase wheel : wheels)
				wheel.update();
			RotaryConnections.finishTick(world);
		}
	}

	private TestRotaryDevice node(int x, int z)
	{
		TestRotaryDevice node = new TestRotaryDevice();
		node.setWorld(world);
		node.setPos(new BlockPos(x, 0, z));
		tiles.put(node.getPos(), node);
		nodes.add(node);
		return node;
	}

	private TileEntityAxleWooden woodenAxle(BlockPos pos, EnumFacing facing)
	{
		TileEntityAxleWooden axle = new TileEntityAxleWooden()
		{
			@Override
			public void updateTileForEvent(SyncEvents event)
			{
			}
		};
		axle.setWorld(world);
		axle.setPos(pos);
		axle.setFacing(facing);
		tiles.put(pos, axle);
		return axle;
	}

	private TileEntityWheelBase wheel(TileEntityWheelBase wheel, int x)
	{
		wheel.setWorld(world);
		wheel.setPos(new BlockPos(x, 0, 0));
		wheel.setFacing(NORTH);
		tiles.put(wheel.getPos(), wheel);
		wheels.add(wheel);
		return wheel;
	}

	private MotorBeltType belt(IRotaryConnector first, IRotaryConnector second)
	{
		MotorBeltType material = mock(MotorBeltType.class);
		when(material.getBeltCategory()).thenReturn(IIRotaryUtils.BELT_CATEGORY);
		when(material.getMaxTorque()).thenReturn(50);
		when(material.getMaxLength()).thenReturn(8);
		when(material.getLossRatio()).thenReturn(.1);
		ImmersiveNetHandler.INSTANCE.directConnections.get(DIMENSION).put(first.getIIPos(),
				Collections.singleton(new Connection(first.getIIPos(), second.getIIPos(), material, 4)));
		ImmersiveNetHandler.INSTANCE.directConnections.get(DIMENSION).put(second.getIIPos(),
				Collections.singleton(new Connection(second.getIIPos(), first.getIIPos(), material, 4)));
		return material;
	}

	private static void assertPower(@Nullable RotaryPower actual, float speed, float torque)
	{
		assertNotNull(actual);
		assertEquals(speed, actual.speed, .0001f);
		assertEquals(torque, actual.torque, .0001f);
	}

	private static void syncRotaryReading(TileEntityIIBase server, RotaryStorage reading,
										  TileEntityIIBase client, RotaryStorage clientReading, String key)
	{
		NBTTagCompound packet = new NBTTagCompound();
		NBTSerialisation.synchroniseFor(server, (serializer, tile) ->
				serializer.serializeForEvent(tile, packet, SyncEvents.TILE_ENERGY_CHANGED));
		assertTrue(packet.hasKey(key));
		client.receiveMessageFromServer(packet);
		assertPower(RotaryPower.input(clientReading), 80, 16);

		NBTTagCompound edited = new NBTTagCompound();
		edited.setTag(key, new RotaryStorage(64, 160).serializeNBT());
		server.receiveMessageFromClient(edited);
		assertPower(RotaryPower.input(reading), 80, 16);

		client.readCustomNBT(packet, false);
		assertPower(RotaryPower.input(clientReading), 80, 16);
	}

	private static final class TestRotaryDevice extends TileEntity
	{
		private EnumFacing[] inputs = new EnumFacing[0], outputs = new EnumFacing[0];
		private RotaryPower source = RotaryPower.STOPPED, received = RotaryPower.STOPPED;

		TestRotaryDevice input(EnumFacing... sides)
		{
			inputs = sides;
			return this;
		}

		TestRotaryDevice output(EnumFacing... sides)
		{
			outputs = sides;
			return this;
		}

		TestRotaryDevice source(float speed, float torque, EnumFacing... sides)
		{
			source = RotaryPower.of(speed, torque);
			return output(sides);
		}

		private final RotaryStorage rotation = new RotaryStorage()
		{
			@Override
			public RotationSide getSide(EnumFacing side)
			{
				boolean input = Arrays.asList(inputs).contains(side);
				boolean output = Arrays.asList(outputs).contains(side);
				return input?(output?RotationSide.BOTH: RotationSide.INPUT): output?RotationSide.OUTPUT: RotationSide.NONE;
			}

			@Override
			public RotaryPower transmitRotaryPower(RotaryPower input)
			{
				return source.merge(input);
			}

		};

		private RotaryStorage capability = rotation;

		void updateRotary()
		{
			RotaryPower input = rotation.readInputs(world, pos);
			received = input;
			if(outputs.length > 0)
				rotation.publishOutput(world, pos, rotation.transmitRotaryPower(input));
		}

		@Override
		public <T> T getCapability(Capability<T> capability, EnumFacing side)
		{
			return capability==CapabilityRotaryEnergy.ROTARY_ENERGY?CapabilityRotaryEnergy.ROTARY_ENERGY.cast(this.capability): super.getCapability(capability, side);
		}
	}
}
