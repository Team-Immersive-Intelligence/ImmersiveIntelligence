package pl.pabilo8.immersiveintelligence.common.block.rotary_device.tileentity;

import blusunrize.immersiveengineering.api.ApiUtils;
import blusunrize.immersiveengineering.api.IEEnums.SideConfig;
import blusunrize.immersiveengineering.api.Lib;
import blusunrize.immersiveengineering.api.fluid.IFluidPipe;
import blusunrize.immersiveengineering.common.Config.IEConfig;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IConfigurableSides;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IDirectionalTile;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IHasDummyBlocks;
import blusunrize.immersiveengineering.common.blocks.metal.TileEntityFluidPipe;
import blusunrize.immersiveengineering.common.util.ChatUtils;
import blusunrize.immersiveengineering.common.util.Utils;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidTankProperties;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import pl.pabilo8.immersiveintelligence.api.rotary.capability.CapabilityRotaryEnergy;
import pl.pabilo8.immersiveintelligence.api.rotary.capability.RotaryStorage;
import pl.pabilo8.immersiveintelligence.api.rotary.value.RotaryLimits;
import pl.pabilo8.immersiveintelligence.api.rotary.value.RotaryManager;
import pl.pabilo8.immersiveintelligence.api.utils.tools.IAdvancedTextOverlay;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Machines.MechanicalPump;
import pl.pabilo8.immersiveintelligence.common.IIContent;
import pl.pabilo8.immersiveintelligence.common.block.rotary_device.BlockIIMechanicalDevice1.IIBlockTypes_MechanicalDevice1;
import pl.pabilo8.immersiveintelligence.common.util.RotaryConnections;
import pl.pabilo8.immersiveintelligence.common.util.block.IIBlockInterfaces.ICustomBlockBounds;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT.SyncEvents;
import pl.pabilo8.immersiveintelligence.common.util.raytracer.AxisAlignedFacingBB;
import pl.pabilo8.immersiveintelligence.common.util.tile.TileEntityIIBase;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;

import static net.minecraft.block.Block.FULL_BLOCK_AABB;

/**
 * @author Pabilo8 (pabilo@iiteam.net)
 * @updated 08.12.2026
 * @ii-approved 0.3.1
 * @since 03.10.2020
 */
public class TileEntityMechanicalPump extends TileEntityIIBase implements ITickable, ICustomBlockBounds, IHasDummyBlocks, IConfigurableSides,
		IFluidPipe, IAdvancedTextOverlay, IDirectionalTile
{
	private static final AxisAlignedFacingBB DUMMY_BOUNDS = new AxisAlignedFacingBB(.1875, 0, .1875, .8125, 1, .8125);

	public int[] sideConfig = new int[]{0, -1, -1, -1, -1, -1};
	public boolean dummy = false;
	public FluidTank tank = new FluidTank(1000);
	public boolean placeCobble = true;
	public EnumFacing facing = EnumFacing.NORTH;
	@SyncNBT(name = "rotation", time = 0, events = SyncEvents.TILE_ENERGY_CHANGED)
	public RotaryManager rotary = new RotaryManager(this, () -> pos.up(), () -> getFacing().getOpposite(), this::getConfiguredRotaryLimits,
			() -> updateTileForEvent(SyncEvents.TILE_ENERGY_CHANGED));
	boolean checkingArea = false;
	Fluid searchFluid = null;
	ArrayList<BlockPos> openList = new ArrayList<>();
	ArrayList<BlockPos> closedList = new ArrayList<>();
	ArrayList<BlockPos> checked = new ArrayList<>();
	SidedFluidHandler[] sidedFluidHandler = new SidedFluidHandler[6];

	//--- Handling ---//

	@Override
	public void update()
	{
		ApiUtils.checkForNeedlessTicking(this);
		if(dummy||world.isRemote)
			return;

		if(rotary.update())
			return;

		//Push stored fluid
		if(tank.getFluidAmount() > 0)
			tank.drain(outputFluid(tank.getFluid(), false), true);
		float workRate = rotary.getWorkRate();
		int fluidThroughput = (int)(1000*workRate);
		if(world.isBlockIndirectlyGettingPowered(getPos()) > 0||world.isBlockIndirectlyGettingPowered(getPos().add(0, 1, 0)) > 0)
		{
			for(EnumFacing f : EnumFacing.values())
				if(sideConfig[f.ordinal()]==0)
				{
					BlockPos output = getPos().offset(f);
					TileEntity tile = Utils.getExistingTileEntity(world, output);
					if(tile!=null&&tile.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, f.getOpposite()))
					{
						IFluidHandler handler = tile.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, f.getOpposite());
						assert handler!=null;
						FluidStack drain = handler.drain(fluidThroughput, false);
						if(drain==null||drain.amount <= 0)
							continue;
						int out = this.outputFluid(drain, false);
						handler.drain(out, true);
					}
					else if(world.getTotalWorldTime()%20==((getPos().getX()^getPos().getZ())&19)&&
							world.getBlockState(getPos().offset(f)).getBlock()==Blocks.WATER&&IEConfig.Machines.pump_infiniteWater
							&&tank.fill(new FluidStack(FluidRegistry.WATER, fluidThroughput), false)==1000)
					{
						int connectedSources = 0;
						for(EnumFacing f2 : EnumFacing.HORIZONTALS)
						{
							IBlockState waterState = world.getBlockState(getPos().offset(f).offset(f2));
							if(waterState.getBlock()==Blocks.WATER&&Blocks.WATER.getMetaFromState(waterState)==0)
								connectedSources++;
						}
						if(connectedSources > 1)
							this.tank.fill(new FluidStack(FluidRegistry.WATER, fluidThroughput), true);
					}
				}
			//Drain fluid blocks
			if(world.getTotalWorldTime()%40==(((getPos().getX()^getPos().getZ()))%40+40)%40)
				if(closedList.isEmpty())
					prepareAreaCheck();
				else
				{
					int target = closedList.size()-1;
					BlockPos pos = closedList.get(target);
					FluidStack fs = Utils.drainFluidBlock(world, pos, false);
					if(fs==null)
						closedList.remove(target);
					else if(tank.fill(fs, false)==fs.amount&&workRate > 0)
					{
						fs = Utils.drainFluidBlock(world, pos, true);
						if(IEConfig.Machines.pump_placeCobble&&placeCobble)
							world.setBlockState(pos, Blocks.COBBLESTONE.getDefaultState());
						this.tank.fill(fs, true);
						closedList.remove(target);
					}
				}
		}

		if(checkingArea)
			checkAreaTick();
	}

	//--- Rotary Limits ---//

	private RotaryLimits getConfiguredRotaryLimits()
	{
		return new RotaryLimits(MechanicalPump.speedMin, MechanicalPump.speedEfficient, MechanicalPump.speedBreaking,
				MechanicalPump.torqueMin, MechanicalPump.torqueEfficient, MechanicalPump.torqueBreaking);
	}

	//--- Fluid Transfer ---//

	public void prepareAreaCheck()
	{
		openList.clear();
		closedList.clear();
		checked.clear();
		for(EnumFacing f : EnumFacing.values())
			if(sideConfig[f.ordinal()]==0)
			{
				openList.add(getPos().offset(f));
				checkingArea = true;
			}
	}

	public void checkAreaTick()
	{
		BlockPos next;
		final int closedListMax = 2048;
		int timeout = 0;
		while(timeout < 64&&closedList.size() < closedListMax&&!openList.isEmpty())
		{
			timeout++;
			next = openList.get(0);
			if(!checked.contains(next))
			{
				Fluid fluid = Utils.getRelatedFluid(world, next);
				if(fluid!=null&&(fluid!=FluidRegistry.WATER||!IEConfig.Machines.pump_infiniteWater)&&(searchFluid==null||fluid==searchFluid))
				{
					if(searchFluid==null)
						searchFluid = fluid;

					if(Utils.drainFluidBlock(world, next, false)!=null)
						closedList.add(next);
					for(EnumFacing f : EnumFacing.values())
					{
						BlockPos pos2 = next.offset(f);
						fluid = Utils.getRelatedFluid(world, pos2);
						if(!checked.contains(pos2)&&!closedList.contains(pos2)&&!openList.contains(pos2)&&fluid!=null&&(fluid!=FluidRegistry.WATER||!IEConfig.Machines.pump_infiniteWater)&&(searchFluid==null||fluid==searchFluid))
							openList.add(pos2);
					}
				}
				checked.add(next);
			}
			openList.remove(0);
		}
		if(closedList.size() >= closedListMax||openList.isEmpty())
			checkingArea = false;
	}

	public int outputFluid(FluidStack fs, boolean simulate)
	{
		if(fs==null)
			return 0;

		int canAccept = fs.amount;
		if(canAccept <= 0)
			return 0;

		final int fluidForSort = canAccept;
		int sum = 0;
		HashMap<DirectionalFluidOutput, Integer> sorting = new HashMap<>();
		for(EnumFacing f : EnumFacing.values())
			if(sideConfig[f.ordinal()]==1)
			{
				TileEntity tile = Utils.getExistingTileEntity(world, getPos().offset(f));
				if(tile!=null&&tile.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, f.getOpposite()))
				{
					IFluidHandler handler = tile.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, f.getOpposite());
					FluidStack insertResource = Utils.copyFluidStackWithAmount(fs, fs.amount, true);
					if(tile instanceof TileEntityFluidPipe&&canOutputPressurized(true))
					{
						insertResource.tag = new NBTTagCompound();
						insertResource.tag.setBoolean("pressurized", true);
					}
					int temp = handler.fill(insertResource, false);
					if(temp > 0)
					{
						sorting.put(new DirectionalFluidOutput(handler, tile, f), temp);
						sum += temp;
					}
				}
			}
		if(sum > 0)
		{
			int f = 0;
			int i = 0;
			for(DirectionalFluidOutput output : sorting.keySet())
			{
				float prio = sorting.get(output)/(float)sum;
				int amount = (int)(fluidForSort*prio);
				if(i++==sorting.size()-1)
					amount = canAccept;
				FluidStack insertResource = Utils.copyFluidStackWithAmount(fs, amount, true);
				if(output.containingTile instanceof TileEntityFluidPipe&&canOutputPressurized(true))
				{
					insertResource.tag = new NBTTagCompound();
					insertResource.tag.setBoolean("pressurized", true);
				}
				int r = output.output.fill(insertResource, !simulate);
				f += r;
				canAccept -= r;
				if(canAccept <= 0)
					break;
			}
			return f;
		}
		return 0;
	}

	@Override
	public boolean canOutputPressurized(boolean consumePower)
	{
		return rotary.getWorkRate() > 0;
	}

	@Override
	public boolean hasOutputConnection(EnumFacing side)
	{
		return side!=null&&this.sideConfig[side.ordinal()]==1;
	}

	//--- Capabilities ---//

	@Override
	public boolean hasCapability(@Nonnull Capability<?> capability, @Nullable EnumFacing facing)
	{
		if(capability==CapabilityRotaryEnergy.ROTARY_ENERGY)
			return getCapability(capability, facing)!=null;
		if(capability==CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY&&facing!=null&&!dummy)
			return true;
		return super.hasCapability(capability, facing);
	}

	@Nullable
	@Override
	public <T> T getCapability(@Nonnull Capability<T> capability, @Nullable EnumFacing facing)
	{
		if(capability==CapabilityRotaryEnergy.ROTARY_ENERGY)
		{
			if(!dummy||!hasWorld())
				return null;
			BlockPos basePos = pos.down();
			if(!world.isBlockLoaded(basePos))
				return null;

			//The base determines the rotary input face
			TileEntity base = world.getTileEntity(basePos);
			if(base instanceof TileEntityMechanicalPump&&!base.isInvalid())
			{
				TileEntityMechanicalPump pump = (TileEntityMechanicalPump)base;
				RotaryStorage storage = pump.rotary.getStorage();
				if(!pump.isDummy()&&(facing==null||storage.getSide(facing).canInput()))
					return CapabilityRotaryEnergy.ROTARY_ENERGY.cast(storage);
			}
			return null;
		}
		if(capability==CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY&&facing!=null&&!dummy)
		{
			if(sidedFluidHandler[facing.ordinal()]==null)
				sidedFluidHandler[facing.ordinal()] = new SidedFluidHandler(this, facing);
			return (T)sidedFluidHandler[facing.ordinal()];
		}
		return super.getCapability(capability, facing);
	}

	//--- IConfigurableSides ---//

	@Nonnull
	@Override
	public SideConfig getSideConfig(int side)
	{
		return (side >= 0&&side < 6)?SideConfig.values()[this.sideConfig[side]+1]: SideConfig.NONE;
	}

	@Override
	public boolean toggleSide(int side, @Nonnull EntityPlayer p)
	{
		if(side!=1&&!dummy)
		{
			sideConfig[side]++;
			if(sideConfig[side] > 1)
				sideConfig[side] = -1;
			this.markDirty();
			this.markContainingBlockForUpdate(null);
			world.addBlockEvent(getPos(), this.getBlockType(), 0, 0);
			return true;
		}
		else if(p.isSneaking())
		{
			TileEntityMechanicalPump master = this;
			if(dummy)
			{
				TileEntity tmp = world.getTileEntity(pos.down());
				if(tmp instanceof TileEntityMechanicalPump)
					master = (TileEntityMechanicalPump)tmp;
			}
			master.placeCobble = !master.placeCobble;
			ChatUtils.sendServerNoSpamMessages(p, new TextComponentTranslation(Lib.CHAT_INFO+"pump.placeCobble."+master.placeCobble));
			return true;
		}
		return false;
	}

	//--- IDirectionalTile ---//

	@Nonnull
	@Override
	public EnumFacing getFacing()
	{
		return facing;
	}

	@Override
	public void setFacing(EnumFacing facing)
	{
		if(facing.getAxis().isHorizontal())
			this.facing = facing;
		else
			this.facing = EnumFacing.NORTH;

		if(hasWorld()&&!world.isRemote)
			RotaryConnections.invalidate(world);
		if(isDummy())
		{
			TileEntity tileEntity = world.getTileEntity(pos.down());
			if(tileEntity instanceof TileEntityMechanicalPump)
				((TileEntityMechanicalPump)tileEntity).setFacing(facing);
		}
	}

	@Override
	public int getFacingLimitation()
	{
		return 2;
	}

	@Override
	public boolean mirrorFacingOnPlacement(@Nonnull EntityLivingBase placer)
	{
		return false;
	}

	@Override
	public boolean canHammerRotate(@Nonnull EnumFacing side, float hitX, float hitY, float hitZ, @Nonnull EntityLivingBase entity)
	{
		return isDummy();
	}

	@Override
	public boolean canRotate(@Nonnull EnumFacing axis)
	{
		return isDummy();
	}

	//--- IHasDummyBlocks ---//

	@Override
	public boolean isDummy()
	{
		return dummy;
	}

	@Override
	public void placeDummies(BlockPos pos, @Nonnull IBlockState state, @Nonnull EnumFacing side, float hitX, float hitY, float hitZ)
	{
		world.setBlockState(pos.add(0, 1, 0), state);
		TileEntity tile = world.getTileEntity(pos.add(0, 1, 0));
		assert tile instanceof TileEntityMechanicalPump;
		((TileEntityMechanicalPump)tile).dummy = true;
	}

	@Override
	public void breakDummies(@Nonnull BlockPos pos, @Nonnull IBlockState state)
	{
		for(int i = 0; i <= 1; i++)
			if(Utils.isBlockAt(world, getPos().add(0, dummy?-1: 0, 0).add(0, i, 0), IIContent.blockMechanicalDevice1, IIBlockTypes_MechanicalDevice1.MECHANICAL_PUMP.getMeta()))
				world.setBlockToAir(getPos().add(0, dummy?-1: 0, 0).add(0, i, 0));
	}

	//--- ICustomBlockBounds ---//

	@Nonnull
	@Override
	public AxisAlignedBB getBoundingBox()
	{
		return dummy?DUMMY_BOUNDS.getFacing(EnumFacing.NORTH, false): FULL_BLOCK_AABB;
	}

	//--- IAdvancedTextOverlay ---//

	@SideOnly(Side.CLIENT)
	@Override
	public String[] getOverlayText(EntityPlayer player, RayTraceResult mop)
	{
		if(Utils.isHammer(player.getHeldItem(EnumHand.MAIN_HAND))&&IEConfig.colourblindSupport&&!dummy)
		{
			int i = sideConfig[Math.min(sideConfig.length-1, mop.sideHit.ordinal())];
			int j = sideConfig[Math.min(sideConfig.length-1, mop.sideHit.getOpposite().ordinal())];
			return new String[]{
					I18n.format(Lib.DESC_INFO+"blockSide.facing")
							+": "+I18n.format(Lib.DESC_INFO+"blockSide.connectFluid."+i),
					I18n.format(Lib.DESC_INFO+"blockSide.opposite")
							+": "+I18n.format(Lib.DESC_INFO+"blockSide.connectFluid."+j)
			};
		}
		return null;
	}

	//--- NBT ---//

	@Override
	public void readCustomNBT(@Nonnull NBTTagCompound nbt, boolean descPacket)
	{
		super.readCustomNBT(nbt, descPacket);
		sideConfig = nbt.getIntArray("sideConfig");
		if(sideConfig==null||sideConfig.length!=6)
			sideConfig = new int[]{0, -1, -1, -1, -1, -1};
		dummy = nbt.getBoolean("dummy");
		if(nbt.hasKey("placeCobble"))
			placeCobble = nbt.getBoolean("placeCobble");
		tank.readFromNBT(nbt.getCompoundTag("tank"));
		facing = EnumFacing.getFront(nbt.getInteger("facing"));

		if(descPacket)
			this.markContainingBlockForUpdate(null);
	}

	@Override
	public void writeCustomNBT(@Nonnull NBTTagCompound nbt, boolean descPacket)
	{
		super.writeCustomNBT(nbt, descPacket);
		nbt.setIntArray("sideConfig", sideConfig);
		nbt.setBoolean("dummy", dummy);
		nbt.setBoolean("placeCobble", placeCobble);
		nbt.setTag("tank", tank.writeToNBT(new NBTTagCompound()));
		nbt.setInteger("facing", facing.ordinal());
	}

	@Override
	public void receiveMessageFromClient(@Nonnull NBTTagCompound message)
	{
		//Keep rotary readings server-side
	}

	//--- Fluid Handlers ---//

	static class SidedFluidHandler implements IFluidHandler
	{
		TileEntityMechanicalPump pump;
		EnumFacing facing;

		SidedFluidHandler(TileEntityMechanicalPump pump, EnumFacing facing)
		{
			this.pump = pump;
			this.facing = facing;
		}

		@Override
		public int fill(FluidStack resource, boolean doFill)
		{
			if(resource==null||pump.sideConfig[facing.ordinal()]!=0)
				return 0;
			return pump.tank.fill(resource, doFill);
		}

		@Override
		public FluidStack drain(FluidStack resource, boolean doDrain)
		{
			if(resource==null)
				return null;
			return this.drain(resource.amount, doDrain);
		}

		@Override
		public FluidStack drain(int maxDrain, boolean doDrain)
		{
			if(pump.sideConfig[facing.ordinal()]!=1)
				return null;
			return pump.tank.drain(maxDrain, doDrain);
		}

		@Override
		public IFluidTankProperties[] getTankProperties()
		{
			return pump.tank.getTankProperties();
		}
	}

	public static class DirectionalFluidOutput
	{
		IFluidHandler output;
		EnumFacing direction;
		TileEntity containingTile;

		public DirectionalFluidOutput(IFluidHandler output, TileEntity containingTile, EnumFacing direction)
		{
			this.output = output;
			this.direction = direction;
			this.containingTile = containingTile;
		}
	}
}
