package pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.tileentity;

import blusunrize.immersiveengineering.common.blocks.metal.TileEntityCrusher;
import flaxbeard.immersivepetroleum.api.crafting.LubricantHandler;
import flaxbeard.immersivepetroleum.api.crafting.LubricatedHandler;
import flaxbeard.immersivepetroleum.api.crafting.LubricatedHandler.LubricatedTileInfo;
import flaxbeard.immersivepetroleum.common.blocks.metal.TileEntityAutoLubricator.CrusherLubricationHandler;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import pl.pabilo8.immersiveintelligence.api.DecontaminatorHandler;
import pl.pabilo8.immersiveintelligence.api.protection.protection.RadiationCenter;
import pl.pabilo8.immersiveintelligence.api.protection.protection.RadiationHandler;
import pl.pabilo8.immersiveintelligence.client.gui.deco.component.storage.DecoProgressRing;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Machines.Decontaminator;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.tileentity.decontaminator.DecontaminationFlightPath;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.tileentity.decontaminator.DroneHangar;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.tileentity.decontaminator.DroneHangar.Bay;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.tileentity.decontaminator.DroneHangar.DecontaminatorDroneState;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.tileentity.decontaminator.TileEntityDecontaminator;
import pl.pabilo8.immersiveintelligence.common.compat.ImmersivePetroleumHelper;
import pl.pabilo8.immersiveintelligence.common.entity.vehicle.EntityDecontaminationDrone;
import pl.pabilo8.immersiveintelligence.common.util.DecontaminatorEffectMatrix;
import pl.pabilo8.immersiveintelligence.common.util.DecontaminatorEffectMatrix.SprayLine;
import pl.pabilo8.immersiveintelligence.common.util.fluid.FilteredMultiFluidTank;
import pl.pabilo8.immersiveintelligence.test.GameTestBasic;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Checks the order of spray passes and the service limits for departing drones.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 16.12.2026
 */
class DecontaminatorTest extends GameTestBasic
{
	private static World world;
	private static Fluid fluid;

	@BeforeAll
	static void prepareTerrain()
	{
		world = mock(World.class);
		fluid = new Fluid("ii_test_decontaminator", FluidRegistry.WATER.getStill(), FluidRegistry.WATER.getFlowing());
		IBlockState state = mock(IBlockState.class);
		DecontaminatorHandler.register(fluid, state, state);
		when(world.isBlockLoaded(any(BlockPos.class))).thenReturn(true);
		when(world.getHeight(any(BlockPos.class))).thenAnswer(call -> call.getArgument(0));
		when(world.getBlockState(any(BlockPos.class))).thenReturn(state);
	}

	private DecontaminatorEffectMatrix matrix()
	{
		return new DecontaminatorEffectMatrix(16)
		{
			@Override
			public boolean canSpray(World world, BlockPos target, int height)
			{
				return true;
			}
		};
	}

	//--- Surface Treatments ---//

	@Test
	void blockConversionsUseTheStandardDose()
	{
		BlockPos target = BlockPos.ORIGIN;
		IBlockState state = world.getBlockState(target);
		DecontaminatorHandler.Treatment treatment = DecontaminatorHandler.getTreatment(world, target, fluid);
		assertNotNull(treatment);
		assertEquals(Decontaminator.dose, treatment.getDose(Decontaminator.droneTank));
		WorldServer server = mock(WorldServer.class);
		when(server.setBlockState(target, state, 3)).thenReturn(true);
		assertTrue(treatment.apply(server, target, state, Decontaminator.dose));
	}

	//--- Target Selection ---//

	@Test
	void startsAtFourDistinctCentres()
	{
		DecontaminatorEffectMatrix matrix = matrix();
		BlockPos base = new BlockPos(-27, 70, 56);
		int[] x = {-8, -8, 8, 8}, z = {8, -8, -8, 8};
		for(int area = 0; area < 4; area++)
		{
			SprayLine line = matrix.getTarget(world, base, fluid, area, pos -> false);
			assertNotNull(line);
			assertEquals(base.add(x[area], 0, z[area]), line.first);
			assertEquals(4, line.length);
		}
	}

	@Test
	void finishesHomeSurveyBeforeUsingAnotherQuadrant()
	{
		DecontaminatorEffectMatrix matrix = matrix();
		BlockPos last = new BlockPos(0, 0, 1);
		BlockPos other = new BlockPos(-8, 0, -8);
		SprayLine line = null;
		for(int i = 0; i < 20&&line==null; i++)
			line = matrix.getTarget(world, BlockPos.ORIGIN, fluid, 0,
					pos -> !pos.equals(last)&&!pos.equals(last.east())&&!pos.equals(other));
		assertNotNull(line);
		assertEquals(last, line.first);
		assertEquals(1, line.length);
		assertNull(matrix.getTarget(world, BlockPos.ORIGIN, fluid, 0, pos -> !pos.equals(other)));
		assertTrue(matrix.isSearching(fluid, 0));
		assertFalse(matrix.isSearching(fluid, 1));
		for(int i = 0; i < 20&&matrix.isSearching(fluid, 0); i++)
			line = matrix.getTarget(world, BlockPos.ORIGIN, fluid, 0, pos -> !pos.equals(other));
		assertNotNull(line);
		assertEquals(other, line.first);
	}

	@Test
	void stopsAfterAllColumnsHaveBeenChecked()
	{
		DecontaminatorEffectMatrix matrix = matrix();
		for(int i = 0; i < 17; i++)
			assertNull(matrix.getTarget(world, BlockPos.ORIGIN, fluid, 0, pos -> true));
		assertFalse(matrix.isSearching(fluid, 0));
	}

	//--- Drone Separation ---//

	@Test
	void outboundDroneClimbsOverReturningDroneInEitherTickOrder()
	{
		checkCrossing(false, true, false, 5);
		checkCrossing(false, false, false, 5);
		checkCrossing(false, false, false, 0.75);
	}

	@Test
	void equalPriorityDronesCrossAtRightAngles()
	{
		checkCrossing(true, false, false, 5);
		checkCrossing(true, true, false, 5);
	}

	@Test
	void dronesCanPassUnderALowCeiling()
	{
		checkCrossing(false, true, true, 5);
	}

	private void checkCrossing(boolean perpendicular, boolean upperFirst, boolean ceiling, double start)
	{
		World air = mock(World.class);
		when(air.getHeight()).thenReturn(256);
		when(air.isAreaLoaded(any(BlockPos.class), any(BlockPos.class))).thenReturn(true);
		if(ceiling)
		{
			AxisAlignedBB roof = new AxisAlignedBB(-10, 65, -10, 10, 66, 10);
			when(air.getCollisionBoxes(any(EntityDecontaminationDrone.class), any(AxisAlignedBB.class)))
					.thenAnswer(call -> roof.intersects(call.getArgument(1))?
							Collections.singletonList(roof): Collections.emptyList());
		}
		EntityDecontaminationDrone upper = new EntityDecontaminationDrone(null);
		EntityDecontaminationDrone lower = new EntityDecontaminationDrone(null);
		upper.setWorld(air);
		lower.setWorld(air);
		upper.home = BlockPos.ORIGIN.toLong();
		lower.home = new BlockPos(24, 64, 0).toLong();
		lower.returning = !perpendicular;
		upper.setEntityId(perpendicular?3: 1);
		lower.setEntityId(2);
		upper.setPosition(-start, 64, 0);
		lower.setPosition(perpendicular?0: start, 64, perpendicular?-start: 0);
		Vec3d outbound = new Vec3d(5, 64, 0);
		Vec3d inbound = new Vec3d(perpendicular?0: -5, 64, perpendicular?5: 0);
		when(air.getEntitiesWithinAABB(eq(EntityDecontaminationDrone.class), any(AxisAlignedBB.class)))
				.thenReturn(Arrays.asList(upper, lower));

		DecontaminationFlightPath up = new DecontaminationFlightPath(), down = new DecontaminationFlightPath();
		double peak = 0;
		for(int tick = 0; tick < 70; tick++)
		{
			if(upperFirst)
				advance(upper, up, outbound);
			advance(lower, down, inbound);
			if(!upperFirst)
				advance(upper, up, outbound);
			assertEquals(64, lower.posY, 1e-6);
			peak = Math.max(peak, upper.posY-lower.posY);
		}
		assertEquals(ceiling?0: 1.5, peak, 1e-6);
		assertEquals(0, upper.getPositionVector().distanceTo(outbound), 1e-6);
		assertEquals(0, lower.getPositionVector().distanceTo(inbound), 1e-6);
	}

	private void advance(EntityDecontaminationDrone drone, DecontaminationFlightPath path, Vec3d goal)
	{
		Vec3d step = path.nextStep(drone, path.waypoint(drone, goal), 0.24);
		assertTrue(step.lengthVector() <= 0.240001);
		drone.motionX = step.x;
		drone.motionY = step.y;
		drone.motionZ = step.z;
		drone.setPosition(drone.posX+step.x, drone.posY+step.y, drone.posZ+step.z);
		for(EntityDecontaminationDrone other : drone.world.getEntitiesWithinAABB(EntityDecontaminationDrone.class, drone.getEntityBoundingBox()))
			if(drone!=other)
			{
				assertFalse(drone.getEntityBoundingBox().intersects(other.getEntityBoundingBox()));
				if(Math.abs(drone.posX-other.posX) < drone.width&&Math.abs(drone.posZ-other.posZ) < drone.width)
					assertTrue(Math.abs(drone.posY-other.posY) >= 1.5-1e-6);
			}
	}

	//--- Hangar State ---//

	@Test
	void keepsTheEntireSprayLineClearOfOtherBays()
	{
		Bay bay = new Bay();
		BlockPos centre = new BlockPos(-8, 70, 8);
		for(EnumFacing direction : EnumFacing.Plane.HORIZONTAL)
		{
			bay.line = new SprayLine(centre, direction, 4, 2);
			for(int i = 0; i < 4; i++)
				for(int x = -1; x <= 1; x++)
					for(int z = -1; z <= 1; z++)
						assertTrue(bay.reserves(centre.offset(direction, i).add(x, 1, z)));
			assertFalse(bay.reserves(centre.offset(direction, 5)));
			SprayLine next = matrix().getTarget(world, new BlockPos(0, 70, 0), fluid, 0, bay::reserves);
			assertNotNull(next);
			for(int i = 0; i < next.length; i++)
				assertFalse(bay.reserves(next.first.offset(next.direction, i)));
		}
		bay.line = null;
		assertFalse(bay.reserves(centre));
	}

	@Test
	void startsEmptyAndPreservesConstructionAndExistingDrones()
	{
		DroneHangar hangar = new DroneHangar();
		for(Bay bay : hangar.bays)
		{
			assertEquals(DecontaminatorDroneState.REPLACING, bay.state);
			assertEquals(0, bay.health);
			assertEquals(0, bay.progress(5000, 0));
		}
		hangar.bays[0].until = 5000+Decontaminator.replacementTicks;
		hangar.bays[1].state = DecontaminatorDroneState.DOCKED;
		hangar.bays[1].health = Decontaminator.droneHealth;
		DroneHangar restored = new DroneHangar();
		restored.deserializeNBT(hangar.serializeNBT());
		assertEquals(0.5f, restored.bays[0].progress(5000+Decontaminator.replacementTicks/2, 0), 0.001f);
		assertEquals(DecontaminatorDroneState.DOCKED, restored.bays[1].state);
		assertEquals(Decontaminator.droneHealth, restored.bays[1].health);
	}

	//--- Radiation and Lubrication ---//

	@Test
	void reducesOnlyOverlappingRadiationSourcesInTheTreatedDimension()
	{
		RadiationHandler handler = RadiationHandler.INSTANCE;
		int dimension = -7654321;
		BlockPos source = new BlockPos(15, 70, 8);
		BlockPos target = source.east();
		try
		{
			RadiationCenter nearby = handler.addRadiationCenter(dimension, source, 5, 1);
			handler.addRadiationCenter(dimension, target, 4, 0.1f);
			RadiationCenter edge = handler.addRadiationCenter(dimension, target.up(6), 6, 1);
			RadiationCenter other = handler.addRadiationCenter(dimension+1, source, 5, 1);
			handler.reduceRadiationAt(dimension, target, 0.25f);
			assertEquals(0.75f, nearby.getStrength());
			assertNull(handler.getRadiationCenter(dimension, target));
			assertEquals(1, edge.getStrength());
			assertEquals(1, other.getStrength());
		} finally
		{
			handler.removeRadiationCenter(dimension, source);
			handler.removeRadiationCenter(dimension, target);
			handler.removeRadiationCenter(dimension, target.up(6));
			handler.removeRadiationCenter(dimension+1, source);
		}
	}

	@Test
	void lubricatesOnlyTheMasterThroughItsExposedPart() throws ReflectiveOperationException
	{
		Fluid oil = new Fluid("ii_test_drone_oil", FluidRegistry.WATER.getStill(), FluidRegistry.WATER.getFlowing());
		Fluid plantOil = new Fluid("ii_test_drone_plant_oil", FluidRegistry.WATER.getStill(), FluidRegistry.WATER.getFlowing());
		FluidRegistry.registerFluid(oil);
		FluidRegistry.registerFluid(plantOil);
		LubricantHandler.registerLubricant(oil, 3);
		LubricantHandler.registerLubricant(plantOil, 12);
		LubricatedHandler.registerLubricatedTile(TileEntityCrusher.class, new CrusherLubricationHandler());
		new ImmersivePetroleumHelper().loadComplete();
		assertTrue(DecontaminatorHandler.accepts(oil));
		assertTrue(DecontaminatorHandler.accepts(plantOil));

		WorldServer server = mock(WorldServer.class);
		Field provider = World.class.getField("provider");
		provider.setAccessible(true);
		provider.set(server, mock(WorldProvider.class));
		int dimension = -7654322;
		when(server.provider.getDimension()).thenReturn(dimension);
		BlockPos centre = new BlockPos(-8, 70, 8);
		BlockPos top = centre.up();
		TileEntityCrusher master = mock(TileEntityCrusher.class);
		master.formed = true;
		when(master.master()).thenReturn(master);
		when(master.getWorld()).thenReturn(server);
		when(master.getPos()).thenReturn(centre);
		TileEntityCrusher part = mock(TileEntityCrusher.class);
		part.formed = true;
		when(part.master()).thenReturn(master);
		when(server.getTileEntity(centre)).thenReturn(master);
		when(server.getTileEntity(top)).thenReturn(part);
		when(server.getTileEntity(top.east())).thenReturn(part);
		when(server.isBlockLoaded(any(BlockPos.class))).thenReturn(true);
		when(server.getPrecipitationHeight(any(BlockPos.class))).thenAnswer(call -> {
			BlockPos column = call.getArgument(0);
			return new BlockPos(column.getX(), top.getY()+1, column.getZ());
		});
		assertNotNull(Blocks.CHEST);
		IBlockState state = Blocks.CHEST.getDefaultState();
		when(server.getBlockState(any(BlockPos.class))).thenReturn(state);
		LubricatedTileInfo other = new LubricatedTileInfo(dimension+1, centre, 200);
		LubricatedHandler.lubricatedTiles.add(other);
		try
		{
			assertNull(DecontaminatorHandler.getTreatment(server, centre, oil));
			assertNull(DecontaminatorHandler.getTreatment(server, top.east(), oil));
			SprayLine line = matrix().getTarget(server, BlockPos.ORIGIN, oil, 0, pos -> false);
			assertNotNull(line);
			assertEquals(top, line.first);
			assertEquals(1, line.length);
			DecontaminatorHandler.Treatment treatment = DecontaminatorHandler.getTreatment(server, top, oil);
			assertNotNull(treatment);
			master.formed = false;
			assertFalse(treatment.apply(server, top, state, Decontaminator.droneTank));
			master.formed = true;
			sprayMachine(server, line, oil, Decontaminator.droneTank);
			LubricatedTileInfo active = LubricatedHandler.lubricatedTiles.get(LubricatedHandler.lubricatedTiles.size()-1);
			assertEquals(centre, active.pos);
			assertEquals(dimension, active.world);
			assertEquals(4*Decontaminator.droneTank/3, active.ticks);
			assertNull(DecontaminatorHandler.getTreatment(server, top, plantOil));
			LubricatedHandler.lubricatedTiles.remove(active);
			int partialLoad = 2251;
			sprayMachine(server, line, plantOil, partialLoad);
			active = LubricatedHandler.lubricatedTiles.get(LubricatedHandler.lubricatedTiles.size()-1);
			assertEquals(4*partialLoad/12, active.ticks);
		} finally
		{
			LubricatedHandler.lubricatedTiles.remove(other);
			LubricatedHandler.lubricatedTiles.removeIf(info -> info.world==dimension&&info.pos.equals(centre));
		}
	}

	private void sprayMachine(WorldServer server, SprayLine line, Fluid lubricant, int volume)
	{
		TileEntityDecontaminator station = mock(TileEntityDecontaminator.class);
		station.formed = true;
		station.hangar = new DroneHangar();
		when(station.getMatrix()).thenReturn(matrix());
		when(station.getSpawnPoint(0)).thenReturn(new Vec3d(0, 72, 0));
		when(server.getTileEntity(BlockPos.ORIGIN)).thenReturn(station);
		when(server.getHeight()).thenReturn(256);
		when(server.isAreaLoaded(any(BlockPos.class), any(BlockPos.class))).thenReturn(true);

		EntityDecontaminationDrone drone = new EntityDecontaminationDrone(server)
		{
			@Override
			public void onEntityUpdate()
			{
				//Skip vanilla environment checks
			}
		};
		drone.noClip = true;
		drone.energy = Decontaminator.droneEnergy;
		drone.tank.fill(new FluidStack(lubricant, volume), true);
		station.hangar.bays[0].aircraft = drone.getUniqueID();
		station.hangar.bays[0].line = line;
		Vec3d start = new Vec3d(line.first).addVector(0.5, 1+line.height, 0.5)
				.subtract(new Vec3d(line.direction.getDirectionVec()).scale(0.5));
		drone.setPosition(start.x, start.y, start.z);
		for(int tick = 1; tick <= Decontaminator.sprayTicks; tick++)
		{
			drone.onUpdate();
			assertEquals(volume-volume*tick/Decontaminator.sprayTicks, drone.tank.getFluidAmount());
		}
		drone.onUpdate();
		assertTrue(drone.returning);
	}

	//--- Drone Service ---//

	@Test
	void progressRingUsesLiveLimitsAndClampsTheValue()
	{
		DecoProgressRing ring = new DecoProgressRing(0, 0).withLimits(10, 30, () -> 20);
		assertEquals(0.5f, ring.getProgress());
		ring.withScaleMaximum(() -> 50);
		assertEquals(0.25f, ring.getProgress());
		ring.withValueSupplier(() -> 8);
		assertEquals(0, ring.getProgress());
		ring.withValueSupplier(() -> 80);
		assertEquals(1, ring.getProgress());
		ring.withScaleMaximum(() -> 10);
		assertEquals(0, ring.getProgress());
	}

	@Test
	void refusesPartialServiceAndConservesFluid()
	{
		Bay bay = new Bay();
		bay.state = DecontaminatorDroneState.DOCKED;
		bay.health = Decontaminator.droneHealth;
		FilteredMultiFluidTank station = new FilteredMultiFluidTank(FluidRegistry.WATER, 5000, 64000);
		bay.tank.fill(new FluidStack(FluidRegistry.WATER, 250), true);
		assertTrue(bay.refill(station));
		assertEquals(4000, bay.tank.getFluidAmount());
		assertEquals(1250, station.getFluidAmount());
		assertFalse(bay.canDepart(station.getFluidAmount()));
		bay.energy = Decontaminator.droneEnergy;
		bay.health--;
		assertFalse(bay.canDepart(station.getFluidAmount()));
		bay.health++;
		assertTrue(bay.canDepart(station.getFluidAmount()));
		bay.tank.drain(3000, true);
		assertFalse(bay.canDepart(station.getFluidAmount()));
		assertTrue(bay.refill(station));
		assertEquals(2250, bay.tank.getFluidAmount());
		assertEquals(0, station.getFluidAmount());
		assertTrue(bay.canDepart(0));
		bay.tank.drain(2250-Decontaminator.dose+1, true);
		assertFalse(bay.canDepart(0));
	}
}
