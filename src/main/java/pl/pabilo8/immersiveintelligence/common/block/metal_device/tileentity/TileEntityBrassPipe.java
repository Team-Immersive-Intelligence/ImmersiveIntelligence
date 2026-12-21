package pl.pabilo8.immersiveintelligence.common.block.metal_device.tileentity;

import blusunrize.immersiveengineering.api.fluid.IFluidPipe;
import blusunrize.immersiveengineering.common.Config.IEConfig.Machines;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IAdvancedHasObjProperty;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IHammerInteraction;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.INeighbourChangeTile;
import blusunrize.immersiveengineering.common.blocks.metal.TileEntityFluidPipe;
import blusunrize.immersiveengineering.common.util.Utils;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.client.model.obj.OBJModel.OBJState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.FluidTankProperties;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidTankProperties;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import pl.pabilo8.immersiveintelligence.common.util.block.IIBlockInterfaces.ICustomBlockBounds;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.IIMultiblockInterfaces.IAdvancedBounds;
import pl.pabilo8.immersiveintelligence.common.util.raytracer.AxisAlignedFacingBB;
import pl.pabilo8.immersiveintelligence.common.util.tile.TileEntityIIBase;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.*;

import static net.minecraftforge.fluids.capability.CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY;

/**
 * Connects brass pipes to adjacent fluid ports and controls each connection with a hammer.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 21.12.2026
 */
public class TileEntityBrassPipe extends TileEntityIIBase implements IFluidPipe, INeighbourChangeTile, IHammerInteraction,
		IAdvancedHasObjProperty, IAdvancedBounds, ICustomBlockBounds
{
	private static final AxisAlignedBB CENTRE = new AxisAlignedBB(.25, .25, .25, .75, .75, .75);
	private static final AxisAlignedFacingBB ARM = new AxisAlignedFacingBB(.25, .25, 0, .75, .75, .25);
	private static final AxisAlignedFacingBB FLANGE = new AxisAlignedFacingBB(.125, .125, 0, .875, .875, .125);

	@SyncNBT(time = 0)
	public int closedSides;
	@SyncNBT(time = 0)
	public int connections;
	@SyncNBT(time = 0)
	public int flanges;
	private final IFluidHandler[] handlers = new IFluidHandler[6];
	private int boundsMask = -1;
	private AxisAlignedBB bounds;
	private List<AxisAlignedBB> parts;

	//--- Connections ---//

	@Override
	public void onLoad()
	{
		super.onLoad();
		if(!world.isRemote)
			refreshConnections(false);
	}

	@Override
	public void onNeighborBlockChange(@Nonnull BlockPos otherPos)
	{
		if(!world.isRemote)
			refreshConnections(false);
	}

	private void refreshConnections(boolean force)
	{
		int mask = 0;
		for(EnumFacing side : EnumFacing.VALUES)
		{
			if(!hasOutputConnection(side))
				continue;

			//Check adjacent ports
			TileEntity tile = Utils.getExistingTileEntity(world, pos.offset(side));
			if(tile==null||tile.isInvalid())
				continue;
			IFluidHandler handler = tile.getCapability(FLUID_HANDLER_CAPABILITY, side.getOpposite());
			if(handler!=null&&handler.getTankProperties().length > 0)
				mask |= 1<<side.ordinal();
		}
		int ends = getFlanges(mask);
		if(force||connections!=mask||flanges!=ends)
		{
			connections = mask;
			flanges = ends;
			markContainingBlockForUpdate(null);
		}
	}

	private int getFlanges(int mask)
	{
		//Hide internal flanges
		int ends = mask;
		for(EnumFacing side : EnumFacing.VALUES)
			if(mask==((1<<side.ordinal())|(1<<side.getOpposite().ordinal())))
			{
				TileEntity neighbour = Utils.getExistingTileEntity(world, pos.offset(side));
				if(neighbour instanceof TileEntityBrassPipe&&((TileEntityBrassPipe)neighbour).connections==mask)
					ends &= ~(1<<side.ordinal());
			}
		return ends;
	}

	@Override
	public boolean hammerUseSide(@Nonnull EnumFacing side, @Nonnull EntityPlayer player, float hitX, float hitY, float hitZ)
	{
		if(world.isRemote)
			return true;

		//Select the arm
		Vec3d hit = new Vec3d(hitX, hitY, hitZ);
		for(EnumFacing arm : EnumFacing.VALUES)
			if((connections&(1<<arm.ordinal()))!=0&&ARM.getFacing(arm, false).grow(.002).contains(hit)
					||(flanges&(1<<arm.ordinal()))!=0&&FLANGE.getFacing(arm, false).grow(.002).contains(hit))
			{
				side = arm;
				break;
			}

		//Toggle the port
		closedSides ^= 1<<side.ordinal();
		markDirty();
		refreshConnections(true);
		return true;
	}

	//--- Synchronisation ---//

	@Override
	public void readCustomNBT(@Nonnull NBTTagCompound nbt, boolean descPacket)
	{
		int previous = connections, previousFlanges = flanges;
		super.readCustomNBT(nbt, descPacket);
		if(descPacket&&hasWorld()&&world.isRemote&&(previous!=connections||previousFlanges!=flanges))
			world.markBlockRangeForRenderUpdate(pos, pos);
	}

	@Override
	public void receiveMessageFromClient(@Nonnull NBTTagCompound message)
	{
		//Ignore client edits
	}

	//--- Fluid Ports ---//

	@Override
	public boolean canOutputPressurized(boolean consumePower)
	{
		return false;
	}

	@Override
	public boolean hasOutputConnection(@Nullable EnumFacing side)
	{
		return side!=null&&(closedSides&(1<<side.ordinal()))==0;
	}

	@Override
	public boolean hasCapability(@Nonnull Capability<?> capability, @Nullable EnumFacing side)
	{
		if(capability==FLUID_HANDLER_CAPABILITY)
			return hasOutputConnection(side);
		return super.hasCapability(capability, side);
	}

	@Override
	public <T> T getCapability(@Nonnull Capability<T> capability, @Nullable EnumFacing side)
	{
		if(capability==FLUID_HANDLER_CAPABILITY&&side!=null&&hasOutputConnection(side))
		{
			int index = side.ordinal();
			if(handlers[index]==null)
				handlers[index] = new BrassPipeFluidHandler(this, side);
			return FLUID_HANDLER_CAPABILITY.cast(handlers[index]);
		}
		return super.getCapability(capability, side);
	}

	//--- Model ---//

	@Nonnull
	@Override
	@SideOnly(Side.CLIENT)
	public OBJState getOBJState()
	{
		return TileEntityFluidPipe.getStateFromKey(getCacheKey(null));
	}

	@Override
	@SideOnly(Side.CLIENT)
	public String getCacheKey(@Nullable IBlockState state)
	{
		char[] key = "000000".toCharArray();
		for(int i = 0; i < key.length; i++)
			if((connections&(1<<i))!=0)
				key[i] = (flanges&(1<<i))!=0?'2': '1';
		return new String(key);
	}

	//--- Bounds ---//

	@Nonnull
	@Override
	public AxisAlignedBB getBoundingBox()
	{
		getBounds(false);
		return bounds;
	}

	@Override
	public List<AxisAlignedBB> getBounds(boolean collision)
	{
		int mask = connections|(flanges<<6);
		if(boundsMask!=mask)
		{
			//Build world bounds
			bounds = CENTRE;
			parts = new ArrayList<>();
			parts.add(CENTRE.offset(pos));
			for(EnumFacing side : EnumFacing.VALUES)
				if((connections&(1<<side.ordinal()))!=0)
				{
					AxisAlignedBB arm = ARM.getFacing(side, false);
					parts.add(arm.offset(pos));
					bounds = bounds.union(arm);
					if((flanges&(1<<side.ordinal()))!=0)
					{
						AxisAlignedBB flange = FLANGE.getFacing(side, false);
						parts.add(flange.offset(pos));
						bounds = bounds.union(flange);
					}
				}
			boundsMask = mask;
		}
		return parts;
	}

	//--- Fluid Handler ---//

	private static class BrassPipeFluidHandler implements IFluidHandler
	{
		private final TileEntityBrassPipe pipe;
		private final EnumFacing input;
		private final IFluidTankProperties[] properties = {new FluidTankProperties(null, Machines.pipe_transferrate_pressurized, true, false)};

		BrassPipeFluidHandler(TileEntityBrassPipe pipe, EnumFacing input)
		{
			this.pipe = pipe;
			this.input = input;
		}

		@Override
		public IFluidTankProperties[] getTankProperties()
		{
			return properties;
		}

		//--- Fluid Transfer ---//

		@Override
		public int fill(@Nullable FluidStack resource, boolean doFill)
		{
			if(resource==null||resource.amount <= 0||!pipe.hasWorld()||pipe.isInvalid()||!pipe.hasOutputConnection(input))
				return 0;
			World world = pipe.getWorld();
			if(world.isRemote||Utils.getExistingTileEntity(world, pipe.getPos())!=pipe)
				return 0;

			//Check pump pressure
			BlockPos source = pipe.getPos().offset(input);
			TileEntity tile = Utils.getExistingTileEntity(world, source);
			boolean pressurized = resource.tag!=null&&resource.tag.hasKey("pressurized");
			IFluidPipe pump = tile instanceof IFluidPipe?(IFluidPipe)tile: null;
			boolean boost = !pressurized&&pump!=null&&pump.hasOutputConnection(input.getOpposite())&&pump.canOutputPressurized(false);
			int limit = pressurized||boost?Machines.pipe_transferrate_pressurized: Machines.pipe_transferrate;
			FluidStack offer = Utils.copyFluidStackWithAmount(resource, Math.min(resource.amount, limit), true);

			//Measure outlet capacity
			Map<IFluidHandler, Integer> outlets = new LinkedHashMap<>();
			long capacity = findOutlets(world, source, offer, outlets);
			if(!doFill||capacity==0)
				return (int)Math.min(resource.amount, capacity);

			int transferred = distribute(outlets, capacity, offer, resource.amount);
			if(boost&&transferred > Machines.pipe_transferrate)
				pump.canOutputPressurized(true);
			return transferred;
		}

		private int distribute(Map<IFluidHandler, Integer> outlets, long capacity, FluidStack offer, int amount)
		{
			//Share the flow
			int remaining = amount;
			for(Map.Entry<IFluidHandler, Integer> outlet : outlets.entrySet())
			{
				int accepted = outlet.getValue();
				offer.amount = capacity <= remaining?accepted: (int)((remaining*(long)accepted+capacity-1)/capacity);
				remaining -= outlet.getKey().fill(offer, true);
				capacity -= accepted;
				if(remaining==0)
					break;
			}
			return amount-remaining;
		}

		private long findOutlets(World world, BlockPos source, FluidStack offer, Map<IFluidHandler, Integer> outlets)
		{
			Set<TileEntity> visited = new HashSet<>();
			Queue<TileEntity> pending = new ArrayDeque<>();
			visited.add(pipe);
			pending.add(pipe);
			long capacity = 0;
			while(!pending.isEmpty())
			{
				TileEntity current = pending.remove();
				for(EnumFacing side : EnumFacing.VALUES)
				{
					if(!((IFluidPipe)current).hasOutputConnection(side))
						continue;
					BlockPos pos = current.getPos().offset(side);
					if(pos.equals(source))
						continue;
					TileEntity next = Utils.getExistingTileEntity(world, pos);
					if(next==null||next.isInvalid())
						continue;

					//Follow open pipes
					EnumFacing opposite = side.getOpposite();
					if(next instanceof TileEntityBrassPipe||next instanceof TileEntityFluidPipe)
					{
						if(visited.size() < 1024&&((IFluidPipe)next).hasOutputConnection(opposite)&&visited.add(next))
							pending.add(next);
						continue;
					}

					//Count each outlet once
					IFluidHandler handler = next.getCapability(FLUID_HANDLER_CAPABILITY, opposite);
					if(handler==null||outlets.containsKey(handler))
						continue;
					int accepted = handler.fill(offer, false);
					if(accepted > 0)
					{
						outlets.put(handler, accepted);
						capacity += accepted;
					}
				}
			}
			return capacity;
		}

		@Nullable
		@Override
		public FluidStack drain(FluidStack resource, boolean doDrain)
		{
			//No local storage
			return null;
		}

		@Nullable
		@Override
		public FluidStack drain(int maxDrain, boolean doDrain)
		{
			//No local storage
			return null;
		}
	}
}
