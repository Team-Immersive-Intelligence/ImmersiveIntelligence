package pl.pabilo8.immersiveintelligence.common.block.data_device.tileentity;

import blusunrize.immersiveengineering.api.TargetingInfo;
import blusunrize.immersiveengineering.api.energy.wires.IImmersiveConnectable;
import blusunrize.immersiveengineering.api.energy.wires.ImmersiveNetHandler;
import blusunrize.immersiveengineering.api.energy.wires.ImmersiveNetHandler.Connection;
import blusunrize.immersiveengineering.api.energy.wires.WireType;
import blusunrize.immersiveengineering.api.energy.wires.redstone.IRedstoneConnector;
import blusunrize.immersiveengineering.api.energy.wires.redstone.RedstoneWireNetwork;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IBlockBounds;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IRedstoneOutput;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import pl.pabilo8.immersiveintelligence.api.data.DataPacket;
import pl.pabilo8.immersiveintelligence.api.data.IIDataHandlingUtils;
import pl.pabilo8.immersiveintelligence.api.data.device.DataWireNetwork;
import pl.pabilo8.immersiveintelligence.api.data.device.IDataConnector;
import pl.pabilo8.immersiveintelligence.common.IIGUI;
import pl.pabilo8.immersiveintelligence.common.block.data_device.RedstoneConversionOutput;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.tileentity.TileEntityRedstoneDataInterface.ConversionSetting;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT.SyncEvents;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.IIMultiblockInterfaces.IIIGuiMultiblockTile;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.IIMultiblockInterfaces.IIIInventory;
import pl.pabilo8.immersiveintelligence.common.util.raytracer.AxisAlignedFacingBB;
import pl.pabilo8.immersiveintelligence.common.util.tile.TileEntityIIDirectional.FacingLimitation;
import pl.pabilo8.immersiveintelligence.common.util.tile.TileEntityIIDirectional.FacingSettings;
import pl.pabilo8.immersiveintelligence.common.util.tile.TileEntityIIDirectionalConnectable;
import pl.pabilo8.immersiveintelligence.common.wire.IIDataWireType;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Set;

import static blusunrize.immersiveengineering.api.energy.wires.WireType.REDSTONE_CATEGORY;

/**
 * Converts a signal from a data or redstone wire for the attached block.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 02.12.2026
 */
public class TileEntityDataRedstoneConnector extends TileEntityIIDirectionalConnectable
		implements IDataConnector, IRedstoneConnector, IRedstoneOutput, ITickable, IBlockBounds, IIIGuiMultiblockTile, IIIInventory
{
	private static final FacingSettings FACING_SETTINGS = new FacingSettings(FacingLimitation.SIDE_CLICKED)
			.withMirroringOnPlacement(true);
	private static final AxisAlignedFacingBB AABB = new AxisAlignedFacingBB(.25, .25, 0, .75, .75, 1);

	@SyncNBT(events = SyncEvents.TILE_GUI_OPENED)
	public ConversionSetting rule = new ConversionSetting();
	@SyncNBT(events = SyncEvents.TILE_GUI_OPENED)
	public boolean redstoneToData = true;

	private final NonNullList<ItemStack> inventory = NonNullList.create();
	private final RedstoneConversionOutput output = new RedstoneConversionOutput();
	private DataWireNetwork dataNetwork = new DataWireNetwork().add(this);
	private RedstoneWireNetwork redstoneNetwork = new RedstoneWireNetwork().add(this);
	private boolean refreshNetworks = true;
	private int lastInput;

	private void notifyRedstoneOutput()
	{
		world.notifyNeighborsOfStateChange(pos, getBlockType(), false);
		world.notifyNeighborsOfStateChange(pos.offset(facing), getBlockType(), false);
	}

	@Override
	public int getWeakRSOutput(@Nonnull IBlockState state, @Nonnull EnumFacing side)
	{
		return canConnectRedstone(state, side)?output.getLevel(rule.getColor().getMetadata()): 0;
	}

	@Override
	public int getStrongRSOutput(@Nonnull IBlockState state, @Nonnull EnumFacing side)
	{
		return getWeakRSOutput(state, side);
	}

	@Override
	public boolean canConnectRedstone(@Nonnull IBlockState state, @Nullable EnumFacing side)
	{
		return !redstoneToData&&side==facing.getOpposite();
	}

	@Override
	public void update()
	{
		if(world.isRemote)
			return;

		if(output.expire(world.getTotalWorldTime()))
			notifyRedstoneOutput();
		if(refreshNetworks)
		{
			refreshNetworks = false;
			DataWireNetwork.updateConnectors(pos, world, new DataWireNetwork());
			RedstoneWireNetwork.updateConnectors(pos, world, new RedstoneWireNetwork());
		}
	}

	@Override
	public void onConnectivityUpdate(BlockPos pos, int dimension)
	{
		super.onConnectivityUpdate(pos, dimension);
		refreshNetworks = true;
	}

	@Override
	public void receiveMessageFromClient(@Nonnull NBTTagCompound message)
	{
		if(world.isRemote||!message.hasKey("rule", 10)||!message.hasKey("redstoneToData", 1))
			return;

		ConversionSetting updated = new ConversionSetting();
		updated.deserializeNBT(message.getCompoundTag("rule"));
		boolean direction = message.getBoolean("redstoneToData");
		if(updated.matchesRule(rule)&&direction==redstoneToData)
			return;

		boolean cleared = output.clear(rule.getColor().getMetadata());
		rule = updated;
		redstoneToData = direction;
		lastInput = getPortWire(REDSTONE_CATEGORY)==null?0: -1;
		markDirty();
		if(cleared)
			notifyRedstoneOutput();
		onChange();
		updateTileForEvent(SyncEvents.TILE_GUI_OPENED);
	}

	@Override
	public void onChange()
	{
		if(world.isRemote||isInvalid()||!world.isBlockLoaded(pos)||!redstoneToData)
			return;
		byte signal = redstoneNetwork.channelValues[rule.getColor().getMetadata()];
		if(signal==lastInput)
			return;
		lastInput = signal;
		IIDataHandlingUtils.sendPacketAdjacently(new DataPacket().with(rule.getVariable(), rule.getDataFromRedstone(signal)),
				world, pos, facing);
	}

	@Override
	public void updateInput(byte[] signals)
	{
	}

	@Override
	public void onPacketReceive(DataPacket packet)
	{
		if(!world.isRemote&&!isInvalid()&&world.isBlockLoaded(pos)&&!redstoneToData&&packet.has(rule.getVariable())&&
				output.apply(rule, packet, world.getTotalWorldTime()))
		{
			markDirty();
			notifyRedstoneOutput();
		}
	}

	@Override
	public void sendPacket(DataPacket packet)
	{
		dataNetwork.sendPacket(packet, this);
	}

	@Override
	public DataWireNetwork getDataNetwork()
	{
		return dataNetwork;
	}

	@Override
	public void setDataNetwork(DataWireNetwork network)
	{
		dataNetwork = network;
	}

	@Override
	public void onDataChange()
	{
	}

	@Override
	public RedstoneWireNetwork getNetwork()
	{
		return redstoneNetwork;
	}

	@Override
	public void setNetwork(RedstoneWireNetwork network)
	{
		redstoneNetwork = network;
	}

	@Override
	public boolean acceptsWireType(WireType type)
	{
		return IIDataWireType.DATA_CATEGORY.equals(type.getCategory())||REDSTONE_CATEGORY.equals(type.getCategory());
	}

	@Override
	public boolean allowEnergyToPass(@Nullable Connection connection)
	{
		return connection!=null&&REDSTONE_CATEGORY.equals(connection.cableType.getCategory());
	}

	@Override
	public boolean isRelay()
	{
		return false;
	}

	@Override
	public boolean canConnectCable(WireType type, TargetingInfo target, Vec3i offset)
	{
		String category = getPortCategory(target);
		return category.equals(type.getCategory())&&getPortWire(category)==null;
	}

	@Override
	public void connectCable(WireType type, TargetingInfo target, IImmersiveConnectable other)
	{
		if(REDSTONE_CATEGORY.equals(type.getCategory()))
			RedstoneWireNetwork.updateConnectors(pos, world, new RedstoneWireNetwork());
		else
			DataWireNetwork.updateConnectors(pos, world, new DataWireNetwork());
	}

	@Override
	public void removeCable(@Nullable Connection connection)
	{
		super.removeCable(connection);
		if(connection!=null&&!world.isRemote)
		{
			if(REDSTONE_CATEGORY.equals(connection.cableType.getCategory()))
				redstoneNetwork.removeFromNetwork(this);
			else if(IIDataWireType.DATA_CATEGORY.equals(connection.cableType.getCategory()))
				dataNetwork.removeFromNetwork(this);
		}
	}

	@Nullable
	@Override
	public WireType getCableLimiter(TargetingInfo target)
	{
		return target==null?null: getPortWire(getPortCategory(target));
	}

	@Nullable
	private WireType getPortWire(String category)
	{
		Set<Connection> wires = ImmersiveNetHandler.INSTANCE.getConnections(world, pos);
		if(wires!=null)
			for(Connection wire : wires)
				if(category.equals(wire.cableType.getCategory()))
					return wire.cableType;
		return null;
	}

	private String getPortCategory(TargetingInfo target)
	{
		Vec3i right = getPortDirection().getDirectionVec();
		double across = (target.hitX-.5)*right.getX()+(target.hitY-.5)*right.getY()+(target.hitZ-.5)*right.getZ();
		return across < 0?IIDataWireType.DATA_CATEGORY: REDSTONE_CATEGORY;
	}

	private EnumFacing getPortDirection()
	{
		//The positive X axis of the floor model after blockstate rotation.
		return switch(facing)
		{
			case UP -> EnumFacing.WEST;
			case EAST -> EnumFacing.UP;
			case WEST -> EnumFacing.DOWN;
			default -> EnumFacing.EAST;
		};
	}

	@Override
	public Vec3d getConnectionOffset(Connection connection)
	{
		Vec3d across = new Vec3d(getPortDirection().getDirectionVec());
		Vec3d support = new Vec3d(facing.getDirectionVec());
		double port = REDSTONE_CATEGORY.equals(connection.cableType.getCategory())?3/16d: -3/16d;
		return new Vec3d(.5, .5, .5).add(across.scale(port)).subtract(support.scale(.25));
	}

	@Nonnull
	@Override
	protected FacingSettings getFacingSettings()
	{
		return FACING_SETTINGS;
	}

	@Nonnull
	@Override
	public float[] getBlockBounds()
	{
		return AABB.getFacingBounds(facing, false);
	}

	@Override
	public IIGUI getGUI()
	{
		return IIGUI.DATA_REDSTONE_CONNECTOR;
	}

	@Override
	public TileEntityDataRedstoneConnector master()
	{
		return this;
	}

	@Override
	public boolean canOpenGui()
	{
		return true;
	}

	@Nonnull
	@Override
	public NonNullList<ItemStack> getInventory()
	{
		return inventory;
	}

	@Override
	public boolean isStackValid(int slot, ItemStack stack)
	{
		return false;
	}
}
