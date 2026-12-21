package pl.pabilo8.immersiveintelligence.common.block.metal_device.tileentity;

import blusunrize.immersiveengineering.common.Config.IEConfig.Machines;
import blusunrize.immersiveengineering.common.blocks.metal.TileEntityFluidPipe;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.pabilo8.immersiveintelligence.common.IILogger;
import pl.pabilo8.immersiveintelligence.common.block.rotary_device.tileentity.TileEntityMechanicalPump;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.NBTSerialisation;
import pl.pabilo8.immersiveintelligence.test.GameTestBasic;

import java.util.HashMap;
import java.util.Map;

import static net.minecraft.util.EnumFacing.*;
import static net.minecraft.util.math.BlockPos.ORIGIN;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Checks brass pipe connections, transfer limits and persistent side settings.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 21.12.2026
 */
class BrassPipeTest extends GameTestBasic
{
	private final Map<BlockPos, TileEntity> tiles = new HashMap<>();
	private World world;
	private Capability<IFluidHandler> previous, fluid;
	private TileEntityBrassPipe pipe;
	private IFluidHandler input;

	@BeforeEach
	@SuppressWarnings("unchecked")
	void setUp()
	{
		previous = CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY;
		fluid = mock(Capability.class);
		when(fluid.cast(any())).thenAnswer(call -> call.getArgument(0));
		CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY = fluid;
		world = mock(World.class);
		when(world.isBlockLoaded(any(BlockPos.class))).thenReturn(true);
		when(world.getTileEntity(any(BlockPos.class))).thenAnswer(call -> tiles.get(call.getArgument(0, BlockPos.class)));
		when(world.getBlockState(any(BlockPos.class))).thenReturn(Blocks.IRON_BLOCK.getDefaultState());
		pipe = place(ORIGIN, new TileEntityBrassPipe());
		input = pipe.getCapability(fluid, WEST);
	}

	@AfterEach
	void tearDown()
	{
		CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY = previous;
	}

	@Test
	void distributesWithoutReturningFluidToTheSource()
	{
		FluidTank source = tank(ORIGIN.west());
		FluidTank first = tank(ORIGIN.east());
		FluidTank second = tank(ORIGIN.up());
		FluidStack water = new FluidStack(FluidRegistry.WATER, 31);
		assertEquals(31, input.fill(water, false));
		assertEquals(0, first.getFluidAmount()+second.getFluidAmount());
		assertEquals(31, input.fill(water, true));
		assertEquals(31, first.getFluidAmount()+second.getFluidAmount());
		assertEquals(1, Math.abs(first.getFluidAmount()-second.getFluidAmount()));
		assertEquals(0, source.getFluidAmount());
		assertEquals(31, water.amount);
		assertNull(input.drain(10, true));
		assertNull(input.drain(water, true));
	}

	@Test
	void followsMixedLoopsAndRespectsClosedAndUnloadedPorts()
	{
		TileEntityFluidPipe iron = place(ORIGIN.east(), new TileEntityFluidPipe());
		place(ORIGIN.south(), new TileEntityBrassPipe());
		place(ORIGIN.east().south(), new TileEntityBrassPipe());
		FluidTank sink = tank(ORIGIN.east(2));
		FluidStack water = new FluidStack(FluidRegistry.WATER, 2000);
		assertEquals(Machines.pipe_transferrate, input.fill(water, true));
		assertEquals(Machines.pipe_transferrate, sink.getFluidAmount());
		iron.sideConfig[EAST.ordinal()] = -1;
		assertEquals(0, input.fill(water, false));
		iron.sideConfig[EAST.ordinal()] = 0;
		when(world.isBlockLoaded(iron.getPos())).thenReturn(false);
		assertEquals(0, input.fill(water, true));
	}

	@Test
	void acceptsPumpPressureOnlyOnOutputAndPreservesFluidTags()
	{
		TileEntityMechanicalPump pump = place(ORIGIN.west(), new TileEntityMechanicalPump()
		{
			@Override
			public boolean canOutputPressurized(boolean consumePower)
			{
				return true;
			}
		});
		FluidTank sink = tank(ORIGIN.east());
		FluidStack water = new FluidStack(FluidRegistry.WATER, 2000);
		assertEquals(Machines.pipe_transferrate, input.fill(water, false));
		pump.sideConfig[EAST.ordinal()] = 1;
		assertEquals(Machines.pipe_transferrate_pressurized, input.fill(water, false));
		assertEquals(0, sink.getFluidAmount());

		water.tag = new NBTTagCompound();
		water.tag.setBoolean("pressurized", true);
		water.tag.setString("test", "brass");
		assertEquals(Machines.pipe_transferrate_pressurized, input.fill(water, true));
		FluidStack stored = sink.getFluid();
		assertNotNull(stored);
		assertEquals("brass", stored.tag.getString("test"));
		assertFalse(stored.tag.hasKey("pressurized"));
		assertTrue(water.tag.hasKey("pressurized"));
	}

	@Test
	void updatesTheModelAndRejectsStaleHandlersAfterHammerUse()
	{
		tank(ORIGIN.west());
		tank(ORIGIN.east());
		pipe.onLoad();
		assertEquals("000022", pipe.getCacheKey(null));
		assertEquals(0, pipe.getBoundingBox().minX);
		assertEquals(1, pipe.getBoundingBox().maxX);
		EntityPlayer player = mock(EntityPlayer.class);
		pipe.hammerUseSide(UP, player, .125f, .75f, .5f);
		assertEquals("000002", pipe.getCacheKey(null));
		assertFalse(pipe.hasCapability(fluid, WEST));
		assertNull(pipe.getCapability(fluid, WEST));
		assertEquals(0, input.fill(new FluidStack(FluidRegistry.WATER, 50), true));
		pipe.hammerUseSide(WEST, player, .25f, .5f, .5f);
		assertTrue(pipe.hasCapability(fluid, WEST));
		assertEquals("000022", pipe.getCacheKey(null));
	}

	@Test
	void selectsIEGroupsAndHidesInternalFlanges()
	{
		tank(ORIGIN.west());
		TileEntityBrassPipe next = place(ORIGIN.east(), new TileEntityBrassPipe());
		tank(ORIGIN.east(2));
		next.onLoad();
		pipe.onLoad();
		next.onNeighborBlockChange(ORIGIN);
		assertEquals("000021", pipe.getCacheKey(null));
		assertEquals("000012", next.getCacheKey(null));
		assertTrue(pipe.getOBJState().getGroupsWithVisibility(true).contains("pipe_x"));
		assertFalse(pipe.getOBJState().getGroupsWithVisibility(true).contains("con_xMax"));

		tiles.remove(ORIGIN.west());
		tank(ORIGIN.up());
		pipe.onNeighborBlockChange(ORIGIN.up());
		assertTrue(pipe.getOBJState().getGroupsWithVisibility(true).contains("curve"));
	}

	@Test
	void savesClosedPortsAndIgnoresClientEdits()
	{
		Logger previousLogger = IILogger.logger;
		try
		{
			IILogger.logger = LogManager.getLogger("immersiveintelligence-test");
			NBTSerialisation.preInit();
			pipe.closedSides = 1<<WEST.ordinal();
			NBTTagCompound saved = new NBTTagCompound();
			pipe.writeCustomNBT(saved, false);
			TileEntityBrassPipe restored = new TileEntityBrassPipe();
			restored.readCustomNBT(saved, false);
			assertFalse(restored.hasOutputConnection(WEST));
			saved.setInteger("closedSides", 0);
			restored.receiveMessageFromClient(saved);
			assertFalse(restored.hasOutputConnection(WEST));
		} finally
		{
			IILogger.logger = previousLogger;
		}
	}

	private <T extends TileEntity> T place(BlockPos pos, T tile)
	{
		tile.setWorld(world);
		tile.setPos(pos);
		tiles.put(pos, tile);
		return tile;
	}

	private FluidTank tank(BlockPos pos)
	{
		TileEntity tile = place(pos, mock(TileEntity.class));
		FluidTank tank = new FluidTank(4000);
		when(tile.getCapability(eq(fluid), any(EnumFacing.class))).thenReturn(tank);
		return tank;
	}
}
