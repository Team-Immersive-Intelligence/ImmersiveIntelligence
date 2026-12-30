package pl.pabilo8.immersiveintelligence.common.block.multiblock.wooden_multiblock.tileentity;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import org.apache.logging.log4j.LogManager;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import pl.pabilo8.immersiveintelligence.api.SteamEngineFuelHandler;
import pl.pabilo8.immersiveintelligence.api.rotary.capability.CapabilityRotaryEnergy;
import pl.pabilo8.immersiveintelligence.api.rotary.capability.IRotaryEnergy;
import pl.pabilo8.immersiveintelligence.api.rotary.value.RotaryPower;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Machines.DieselEngine;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Machines.SteamEngine;
import pl.pabilo8.immersiveintelligence.common.IILogger;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.wooden_multiblock.multiblock.MultiblockSteamEngine;
import pl.pabilo8.immersiveintelligence.common.entity.tactile.TactileManager;
import pl.pabilo8.immersiveintelligence.common.util.RotaryConnections;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.NBTSerialisation;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.util.MultiblockLocalFacing;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.util.MultiblockPOI;
import pl.pabilo8.immersiveintelligence.test.GameTestBasic;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Tests Steam Engine fluid admission and rotary output in kelvin.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 08.12.2026
 */
class TileEntitySteamEngineTest extends GameTestBasic
{
	private static Fluid fluid;
	private static MultiblockSteamEngine originalStructure;

	@BeforeAll
	static void initialiseEngine()
	{
		if(IILogger.logger==null)
			IILogger.logger = LogManager.getLogger("steam-engine-test");
		NBTSerialisation.preInit();
		originalStructure = MultiblockSteamEngine.INSTANCE;
		MultiblockSteamEngine structure = mock(MultiblockSteamEngine.class);
		when(structure.getSize()).thenReturn(new int[]{1, 1, 1});
		when(structure.getPointsOfInterest(any(MultiblockPOI.class))).thenReturn(new int[0]);
		when(structure.getPointsOfInterest(MultiblockPOI.ROTARY_OUTPUT)).thenReturn(new int[]{0});
		when(structure.getRotation(MultiblockSteamEngine.ROTARY_OUTPUT)).thenReturn(MultiblockLocalFacing.NONE);
		MultiblockSteamEngine.INSTANCE = structure;
		fluid = new Fluid("ii_test_steam_engine", new ResourceLocation("minecraft", "blocks/water_still"),
				new ResourceLocation("minecraft", "blocks/water_flow")).setTemperature(350);
		assertTrue(FluidRegistry.registerFluid(fluid));
	}

	@AfterAll
	static void restoreStructure()
	{
		MultiblockSteamEngine.INSTANCE = originalStructure;
	}

	@AfterEach
	void unregisterEngineFluid()
	{
		SteamEngineFuelHandler.removeFluid(fluid);
	}

	@Test
	void acceptsWaterAndOnlyRegisteredAlternatives()
	{
		TileEntitySteamEngine engine = new TileEntitySteamEngine();
		assertEquals(1000, engine.fluidTank.fill(new FluidStack(FluidRegistry.WATER, 1000), false));

		FluidStack alternative = new FluidStack(fluid, 1000);
		assertEquals(0, engine.fluidTank.fill(alternative, false));
		SteamEngineFuelHandler.addFluid(fluid);
		assertEquals(1000, engine.fluidTank.fill(alternative, false));
		SteamEngineFuelHandler.removeFluid(fluid);
		assertEquals(0, engine.fluidTank.fill(alternative, false));
	}

	@Test
	@SuppressWarnings("unchecked")
	void publishesTheLastWorkingTickThenClearsTheOutput() throws ReflectiveOperationException
	{
		World world = mock(World.class);
		when(world.getBlockState(BlockPos.ORIGIN)).thenReturn(Blocks.AIR.getDefaultState());
		when(world.getTotalWorldTime()).thenReturn(1L);
		List<NBTTagCompound> messages = new ArrayList<>();
		TileEntitySteamEngine engine = new TileEntitySteamEngine()
		{
			@Override
			public TileEntitySteamEngine master()
			{
				return this;
			}

			@Override
			public void sendNBTMessageClient(NBTTagCompound message)
			{
				messages.add(message);
			}
		};
		engine.setWorld(world);
		engine.setPos(BlockPos.ORIGIN);
		engine.formed = true;
		engine.pos = 0;
		engine.facing = EnumFacing.NORTH;
		BlockPos outputPos = engine.getPOIPos(MultiblockPOI.ROTARY_OUTPUT);
		when(world.isBlockLoaded(outputPos)).thenReturn(true);
		when(world.getTileEntity(outputPos)).thenReturn(engine);
		Field tactile = TileEntitySteamEngine.class.getDeclaredField("tactileManager");
		tactile.setAccessible(true);
		tactile.set(engine, mock(TactileManager.class));
		SteamEngineFuelHandler.addFluid(fluid);
		engine.fluidTank.fill(new FluidStack(fluid, SteamEngine.waterPerTick), true);
		engine.inventory.set(MultiblockSteamEngine.SLOT_FUEL, new ItemStack(Items.COAL));
		engine.heat = TileEntitySteamEngine.getFullOutputTemperature()-fluid.getTemperature();

		Capability<IRotaryEnergy> previous = CapabilityRotaryEnergy.ROTARY_ENERGY;
		Capability<IRotaryEnergy> capability = mock(Capability.class);
		when(capability.cast(any())).thenAnswer(call -> call.getArgument(0));
		CapabilityRotaryEnergy.ROTARY_ENERGY = capability;
		try
		{
			assertSame(engine.rotation, engine.getCapability(capability, engine.getDirection(MultiblockSteamEngine.ROTARY_OUTPUT)));
			engine.onUpdate();
			RotaryPower output = engine.rotation.transmitRotaryPower(RotaryPower.STOPPED);
			assertEquals(DieselEngine.producedSpeed, output.speed);
			assertEquals(DieselEngine.producedTorque, output.torque);
			assertEquals(0, engine.fluidTank.getFluidAmount());
			assertEquals(DieselEngine.producedTorque, engine.rotation.getOutputTorque());

			when(world.getTotalWorldTime()).thenReturn(2L);
			engine.onUpdate();
			assertSame(RotaryPower.STOPPED, engine.rotation.transmitRotaryPower(RotaryPower.STOPPED));
			assertEquals(0, engine.rotation.getOutputTorque());
			assertTrue(messages.get(messages.size()-1).hasKey("shaft_output"));
		} finally
		{
			CapabilityRotaryEnergy.ROTARY_ENERGY = previous;
			RotaryConnections.unload(world);
		}
	}

	@Test
	void usesFluidTemperatureAndAddedHeatForRotaryOutput()
	{
		TileEntitySteamEngine engine = new TileEntitySteamEngine();
		assertEquals(0, engine.getTemperature());
		SteamEngineFuelHandler.addFluid(fluid);
		assertEquals(1000, engine.fluidTank.fill(new FluidStack(fluid, 1000), true));
		assertEquals(350, engine.getTemperature());
		assertEquals(0, engine.rotation.getTorque());

		engine.working = true;
		engine.heat = SteamEngine.minimumTemperature-fluid.getTemperature();
		assertEquals(SteamEngine.minimumTemperature, engine.getTemperature());
		assertTrue(engine.rotation.getTorque() > 0);

		engine.heat = TileEntitySteamEngine.getFullOutputTemperature()-fluid.getTemperature();
		assertEquals(TileEntitySteamEngine.getFullOutputTemperature(), engine.getTemperature());
		assertEquals(DieselEngine.producedTorque, engine.rotation.getTorque());
		assertEquals(DieselEngine.producedSpeed, engine.rotation.getRotationSpeed());
	}
}
