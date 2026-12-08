package pl.pabilo8.immersiveintelligence.common.block.multiblock.wooden_multiblock.tileentity;

import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import pl.pabilo8.immersiveintelligence.api.SteamEngineFuelHandler;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Machines.DieselEngine;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Machines.SteamEngine;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.wooden_multiblock.multiblock.MultiblockSteamEngine;
import pl.pabilo8.immersiveintelligence.test.GameTestBasic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests Steam Engine fluid admission and rotary output in kelvin.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 08.12.2026
 */
class TileEntitySteamEngineTest extends GameTestBasic
{
	private static Fluid fluid;

	@BeforeAll
	static void initialiseEngine()
	{
		new MultiblockSteamEngine();
		fluid = new Fluid("ii_test_steam_engine", new ResourceLocation("minecraft", "blocks/water_still"),
				new ResourceLocation("minecraft", "blocks/water_flow")).setTemperature(350);
		assertTrue(FluidRegistry.registerFluid(fluid));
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
