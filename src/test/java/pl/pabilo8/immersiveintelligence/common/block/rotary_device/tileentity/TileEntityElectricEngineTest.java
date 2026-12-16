package pl.pabilo8.immersiveintelligence.common.block.rotary_device.tileentity;

import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.IEnergyStorage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.pabilo8.immersiveintelligence.api.rotary.capability.CapabilityRotaryEnergy;
import pl.pabilo8.immersiveintelligence.api.rotary.capability.IRotaryEnergy;
import pl.pabilo8.immersiveintelligence.api.rotary.capability.RotaryStorage;
import pl.pabilo8.immersiveintelligence.api.rotary.value.RotaryPower;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Machines.ElectricEngine;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.MechanicalDevices;
import pl.pabilo8.immersiveintelligence.common.util.RotaryConnections;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT.SyncEvents;
import pl.pabilo8.immersiveintelligence.test.GameTestBasic;

import static net.minecraft.util.EnumFacing.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Checks the Electric Engine's sided input, power budget and gearing.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 10.12.2026
 */
class TileEntityElectricEngineTest extends GameTestBasic
{
	private TileEntityElectricEngine engine;
	private World world;
	private Capability<IEnergyStorage> previousEnergy;
	private Capability<IRotaryEnergy> previousRotary;

	//--- Setup ---//

	@BeforeEach
	@SuppressWarnings("unchecked")
	void setUp()
	{
		previousEnergy = CapabilityEnergy.ENERGY;
		previousRotary = CapabilityRotaryEnergy.ROTARY_ENERGY;
		CapabilityEnergy.ENERGY = mock(Capability.class);
		when(CapabilityEnergy.ENERGY.cast(any())).thenAnswer(call -> call.getArgument(0));
		CapabilityRotaryEnergy.ROTARY_ENERGY = mock(Capability.class);
		when(CapabilityRotaryEnergy.ROTARY_ENERGY.cast(any())).thenAnswer(call -> call.getArgument(0));

		world = mock(World.class);
		when(world.isBlockLoaded(any(BlockPos.class))).thenReturn(true);
		when(world.getBlockState(any(BlockPos.class))).thenReturn(Blocks.IRON_BLOCK.getDefaultState());
		engine = new TileEntityElectricEngine()
		{
			@Override
			public void updateTileForEvent(SyncEvents event)
			{
			}
		};
		engine.setWorld(world);
		engine.setPos(BlockPos.ORIGIN);
		engine.setFacing(NORTH);
		when(world.getTileEntity(engine.getPos())).thenReturn(engine);
	}

	@AfterEach
	void tearDown()
	{
		CapabilityEnergy.ENERGY = previousEnergy;
		CapabilityRotaryEnergy.ROTARY_ENERGY = previousRotary;
		RotaryConnections.unload(world);
	}

	//--- Power Transfer ---//

	@Test
	void acceptsEnergyOnlyFromTheTopAndSharesTheTickBudget()
	{
		for(EnumFacing face : EnumFacing.VALUES)
		{
			assertEquals(face==UP, engine.hasCapability(CapabilityEnergy.ENERGY, face));
			assertEquals(face==NORTH, engine.hasCapability(CapabilityRotaryEnergy.ROTARY_ENERGY, face));
		}

		IEnergyStorage input = engine.getCapability(CapabilityEnergy.ENERGY, UP);
		assertNotNull(input);
		assertFalse(input.canExtract());
		int limit = ElectricEngine.maxInputPower;
		int firstInput = limit/2;
		assertEquals(0, input.extractEnergy(limit, false));
		assertEquals(limit, input.receiveEnergy(limit, true));
		assertEquals(0, input.getEnergyStored());
		assertEquals(firstInput, input.receiveEnergy(firstInput, false));
		engine.update();

		assertEquals(limit-firstInput, input.receiveEnergy(limit, true));
		assertEquals(limit-firstInput, input.receiveEnergy(limit, false));
		assertEquals(0, input.receiveEnergy(1, false));
		when(world.getTotalWorldTime()).thenReturn(1L);
		engine.update();
		assertEquals(limit, input.receiveEnergy(limit, false));
	}

	@Test
	void publishesTheGearingOfTheEnergyActuallyConsumed()
	{
		IEnergyStorage input = engine.getCapability(CapabilityEnergy.ENERGY, UP);
		assertNotNull(input);
		TileEntity load = mock(TileEntity.class);
		BlockPos loadPos = engine.getPos().north();
		when(load.getPos()).thenReturn(loadPos);
		when(world.getTileEntity(loadPos)).thenReturn(load);
		RotaryStorage receiver = new RotaryStorage()
		{
			@Override
			public RotationSide getSide(EnumFacing side)
			{
				return side==SOUTH?RotationSide.INPUT: RotationSide.NONE;
			}
		};
		when(load.getCapability(CapabilityRotaryEnergy.ROTARY_ENERGY, SOUTH)).thenReturn(receiver);

		input.receiveEnergy(128, false);
		engine.update();
		RotaryPower base = receiver.readInputs(world, loadPos);
		assertSame(RotaryPower.STOPPED, base);

		when(world.getTotalWorldTime()).thenReturn(1L);
		base = receiver.readInputs(world, loadPos);
		assertEquals(128*MechanicalDevices.rofConversionRatio, base.speed*base.torque, .001f);
		assertEquals(8, base.speed/base.torque, .001f);

		engine.torqueSpeedRatio = 2;
		input.receiveEnergy(128, false);
		engine.update();
		when(world.getTotalWorldTime()).thenReturn(2L);
		RotaryPower geared = receiver.readInputs(world, loadPos);
		assertEquals(base.speed/2, geared.speed, .001f);
		assertEquals(base.torque*2, geared.torque, .001f);

		input.receiveEnergy(128, false);
		engine.inputPower = 0;
		engine.update();
		assertEquals(128, input.getEnergyStored());
		assertEquals(0, input.receiveEnergy(1, false));
		when(world.getTotalWorldTime()).thenReturn(3L);
		assertSame(RotaryPower.STOPPED, receiver.readInputs(world, loadPos));
	}
}
