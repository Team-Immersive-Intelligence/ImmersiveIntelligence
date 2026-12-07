package pl.pabilo8.immersiveintelligence.common.block.data_device.tileentity;

import blusunrize.immersiveengineering.api.ApiUtils;
import blusunrize.immersiveengineering.api.TargetingInfo;
import blusunrize.immersiveengineering.api.energy.wires.IImmersiveConnectable;
import blusunrize.immersiveengineering.api.energy.wires.ImmersiveNetHandler;
import blusunrize.immersiveengineering.api.energy.wires.ImmersiveNetHandler.Connection;
import blusunrize.immersiveengineering.api.energy.wires.WireType;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IAdditionalDrops;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IPlayerInteraction;
import blusunrize.immersiveengineering.common.util.Utils;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.*;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import pl.pabilo8.immersiveintelligence.api.data.DataPacket;
import pl.pabilo8.immersiveintelligence.api.data.device.DataWireNetwork;
import pl.pabilo8.immersiveintelligence.api.data.device.IDataConnector;
import pl.pabilo8.immersiveintelligence.api.utils.tools.IAdvancedTextOverlay;
import pl.pabilo8.immersiveintelligence.common.item.data.ItemIIFunctionalCircuit;
import pl.pabilo8.immersiveintelligence.common.util.IIReference;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT.SyncEvents;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.IIMultiblockInterfaces.IAdvancedBounds;
import pl.pabilo8.immersiveintelligence.common.util.raytracer.AxisAlignedFacingBB;
import pl.pabilo8.immersiveintelligence.common.util.tile.TileEntityIIDirectional.FacingLimitation;
import pl.pabilo8.immersiveintelligence.common.util.tile.TileEntityIIDirectional.FacingSettings;
import pl.pabilo8.immersiveintelligence.common.util.tile.TileEntityIIDirectionalConnectable;
import pl.pabilo8.immersiveintelligence.common.wire.IIDataWireType;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * Applies a Functional Circuit to packets between two data wire ports.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 02.12.2026
 */
public class TileEntityCircuitMount extends TileEntityIIDirectionalConnectable implements
		ITickable, IDataConnector, IPlayerInteraction, IAdvancedTextOverlay, IAdditionalDrops, IAdvancedBounds
{
	private static final FacingSettings FACING_SETTINGS = new FacingSettings(FacingLimitation.HORIZONTAL_TOWARDS_CLICKED);
	private static final AxisAlignedFacingBB AABB = new AxisAlignedFacingBB(0, 0, 0, 1, 1, 2/16f);
	private static final AxisAlignedFacingBB AABB_SELECTION = new AxisAlignedFacingBB(0, 0, 0, 1, 1, 6/16f);
	//The packed position is outside the world border.
	private static final long NO_CONNECTION = Long.MIN_VALUE;
	private DataWireNetwork inputNetwork = new DataWireNetwork().add(this);
	private boolean refreshNetwork = true;

	@SyncNBT(events = SyncEvents.TILE_CUSTOM1)
	public ItemStack circuit = ItemStack.EMPTY;
	@SyncNBT
	public long inputEnd = NO_CONNECTION;
	@SyncNBT
	public long outputEnd = NO_CONNECTION;

	@Nonnull
	@Override
	protected FacingSettings getFacingSettings()
	{
		return FACING_SETTINGS;
	}

	@Override
	public void update()
	{
		if(!world.isRemote&&refreshNetwork)
		{
			refreshNetwork = false;
			DataWireNetwork.updateConnectors(pos, world, new DataWireNetwork());
		}
	}

	@Override
	public void onConnectivityUpdate(BlockPos pos, int dimension)
	{
		super.onConnectivityUpdate(pos, dimension);
		refreshNetwork = true;
	}

	//--- Data ports ---//

	@Override
	public boolean acceptsWireType(WireType type)
	{
		return IIDataWireType.DATA_CATEGORY.equals(type.getCategory());
	}

	@Override
	public boolean isRelay()
	{
		return false;
	}

	@Override
	public boolean usesDataConnection(Connection connection)
	{
		return getOtherEnd(connection).toLong()==inputEnd;
	}

	@Override
	public DataWireNetwork getDataNetwork()
	{
		return inputNetwork;
	}

	@Override
	public void setDataNetwork(DataWireNetwork network)
	{
		inputNetwork = network;
	}

	@Override
	public void onDataChange()
	{
	}

	@Override
	public void onPacketReceive(DataPacket packet)
	{
		if(world.isRemote||isInvalid()||!world.isBlockLoaded(pos)||!(circuit.getItem() instanceof ItemIIFunctionalCircuit item))
			return;

		DataPacket result = packet.clone();
		ItemIIFunctionalCircuit.applyOperations(item.getStoredData(circuit), result);
		sendPacket(result);
	}

	@Override
	public void sendPacket(DataPacket packet)
	{
		Connection wire = getPortConnection(outputEnd);
		if(wire==null)
			return;

		IImmersiveConnectable peer = ApiUtils.toIIC(wire.end, world, false);
		if(peer instanceof IDataConnector&&((IDataConnector)peer).usesDataConnection(wire))
			((IDataConnector)peer).getDataNetwork().sendPacket(packet, this);
	}

	@Override
	public boolean canConnectCable(WireType cableType, TargetingInfo target, Vec3i offset)
	{
		return acceptsWireType(cableType)&&(isInput(target.hitX, target.hitZ)?inputEnd: outputEnd)==NO_CONNECTION;
	}

	@Override
	public void connectCable(WireType cableType, TargetingInfo target, IImmersiveConnectable other)
	{
		long end = Utils.toCC(other).toLong();
		if(isInput(target.hitX, target.hitZ))
		{
			inputEnd = end;
			DataWireNetwork.updateConnectors(pos, world, new DataWireNetwork());
		}
		else
			outputEnd = end;
		markDirty();
	}

	@Nullable
	@Override
	public WireType getCableLimiter(TargetingInfo target)
	{
		Connection connection = getPortConnection(isInput(target.hitX, target.hitZ)?inputEnd: outputEnd);
		return connection==null?null: connection.cableType;
	}

	@Nullable
	private Connection getPortConnection(long end)
	{
		if(end==NO_CONNECTION)
			return null;

		Set<Connection> connections = ImmersiveNetHandler.INSTANCE.getConnections(world, pos);
		if(connections!=null)
			for(Connection connection : connections)
				if(connection.end.toLong()==end&&acceptsWireType(connection.cableType))
					return connection;
		return null;
	}

	@Override
	public void removeCable(@Nullable Connection connection)
	{
		//IE first calls this method with null, then calls it for each removed wire.
		if(connection!=null&&acceptsWireType(connection.cableType))
		{
			long end = getOtherEnd(connection).toLong();
			if(end==inputEnd)
			{
				inputEnd = NO_CONNECTION;
				if(!world.isRemote)
					inputNetwork.removeFromNetwork(this);
			}
			else if(end==outputEnd)
				outputEnd = NO_CONNECTION;
		}
		super.removeCable(connection);
	}

	@Override
	public boolean moveConnectionTo(Connection connection, BlockPos newEnd)
	{
		return false;
	}

	@Override
	public Vec3d getConnectionOffset(Connection connection)
	{
		return getPortOffset(usesDataConnection(connection));
	}

	@Override
	public Vec3d getConnectionOffset(Connection connection, TargetingInfo target, Vec3i offset)
	{
		return getPortOffset(isInput(target.hitX, target.hitZ));
	}

	private BlockPos getOtherEnd(Connection connection)
	{
		return pos.equals(connection.start)?connection.end: connection.start;
	}

	private boolean isInput(double hitX, double hitZ)
	{
		EnumFacing right = facing.rotateY();
		return (hitX-.5)*right.getFrontOffsetX()+(hitZ-.5)*right.getFrontOffsetZ() < 0;
	}

	private Vec3d getPortOffset(boolean input)
	{
		EnumFacing right = facing.rotateY();
		double across = (input?-6.5: 6.5)/16;
		double depth = 4/16d;
		return new Vec3d(.5+right.getFrontOffsetX()*across+facing.getFrontOffsetX()*(.5-depth),
				6/16d, .5+right.getFrontOffsetZ()*across+facing.getFrontOffsetZ()*(.5-depth));
	}

	//--- Interaction ---//

	@Override
	public List<AxisAlignedBB> getBounds(boolean collision)
	{
		return Collections.singletonList((collision?AABB: AABB_SELECTION).getFacing(facing, false).offset(pos));
	}

	@Override
	public boolean interact(EnumFacing side, EntityPlayer player, EnumHand hand, ItemStack heldItem, float hitX, float hitY, float hitZ)
	{
		if(circuit.isEmpty())
		{
			if(!(heldItem.getItem() instanceof ItemIIFunctionalCircuit))
				return false;
			if(!world.isRemote)
			{
				circuit = heldItem.copy();
				circuit.setCount(1);
				if(!player.capabilities.isCreativeMode)
					heldItem.shrink(1);
			}
		}
		else
		{
			if(!heldItem.isEmpty()||!player.isSneaking())
				return false;
			if(!world.isRemote)
			{
				player.setHeldItem(hand, circuit);
				circuit = ItemStack.EMPTY;
			}
		}

		if(!world.isRemote)
			updateTileForEvent(SyncEvents.TILE_CUSTOM1);
		return true;
	}

	@Override
	public void receiveMessageFromClient(@Nonnull NBTTagCompound message)
	{
		//The server changes the circuit and port assignments through block and wire interactions.
	}

	@SideOnly(Side.CLIENT)
	@Override
	public String[] getOverlayText(EntityPlayer player, RayTraceResult target)
	{
		return new String[]{I18n.format(IIReference.INFO_KEY+(isInput(target.hitVec.x-pos.getX(), target.hitVec.z-pos.getZ())?
				"circuit_mount.input": "circuit_mount.output"))};
	}

	@Override
	public Collection<ItemStack> getExtraDrops(EntityPlayer player, IBlockState state)
	{
		return circuit.isEmpty()?Collections.emptyList(): Collections.singleton(circuit.copy());
	}
}
