package pl.pabilo8.immersiveintelligence.common.util.multiblock;

import blusunrize.immersiveengineering.api.IEProperties;
import blusunrize.immersiveengineering.api.IEProperties.PropertyBoolInverted;
import blusunrize.immersiveengineering.common.EventHandler;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IMirrorAble;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IUsesBooleanProperty;
import blusunrize.immersiveengineering.common.blocks.TileEntityMultiblockPart;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.NonNullList;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidTank;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import pl.pabilo8.immersiveintelligence.api.data.DataPacket;
import pl.pabilo8.immersiveintelligence.api.data.IIDataHandlingUtils;
import pl.pabilo8.immersiveintelligence.client.fx.utils.ParticleRegistry;
import pl.pabilo8.immersiveintelligence.common.IILogger;
import pl.pabilo8.immersiveintelligence.common.IIUtils;
import pl.pabilo8.immersiveintelligence.common.entity.tactile.TactileManager;
import pl.pabilo8.immersiveintelligence.common.entity.tactile.TactileManager.ITactileListener;
import pl.pabilo8.immersiveintelligence.common.network.IIPacketHandler;
import pl.pabilo8.immersiveintelligence.common.network.messages.MessageIITileSync;
import pl.pabilo8.immersiveintelligence.common.util.IWorldPosProvider;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.DiplomacyHandler;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.property.IOwnableProperty;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.NBTSerialisation;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.IIMultiblockInterfaces.IAdvancedBounds;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.IIMultiblockInterfaces.IIIInventory;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.util.MultiblockPOI;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import javax.vecmath.Vector2f;
import java.util.*;
import java.util.function.Consumer;
import java.util.stream.IntStream;

/**
 * Provides common runtime behaviour for II multiblock tile entities.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @updated 09.08.2026
 * @since 04.08.2022
 */
public abstract class TileEntityMultiblockIIBase<T extends TileEntityMultiblockIIBase<T>> extends TileEntityMultiblockPart<T>
		implements IMirrorAble, IIIInventory, IAdvancedBounds, IWorldPosProvider
{
	public static final String KEY_SYNC_AABB = "_sync_aabb";
	public static final String KEY_SYNC_ALL_VALUES = "_sync_all_values";
	//The multiblock INSTANCE, for easy access
	protected final MultiblockStuctureBase<T> multiblock;

	//--- Reference Variables ---//
	protected List<AxisAlignedBB> aabb = null;
	//Master multiblock cached for faster access
	private T master = null;
	//Contrary to what forge's javadoc says, this has to be done; during onLoad, the NBT data is not properly loaded yet
	private boolean firstTick = true;
	@SyncNBT
	protected long timestamp = 0;
	@SyncNBT(nullable = true)
	public UUID uuid = null;

	protected TileEntityMultiblockIIBase(MultiblockStuctureBase<T> multiblock)
	{
		super(multiblock.getSize());
		this.multiblock = multiblock;
	}

	//--- Update Function, Optimization ---//

	@Override
	public final void update()
	{
		//Optimize
		if(!getWorld().isRemote&&isDummy())
		{
			EventHandler.REMOVE_FROM_TICKING.add(this);
			uuid = null;
			dummyCleanup();
			return;
		}
		//On client
		if(isDummy())
			return;

		//First Tick
		if(firstTick)
		{
			timestamp = world.getTotalWorldTime();
			getUUID();
			onBeforeFirstTick();
			firstTick = false;
		}
		//Tick
		onUpdate();
	}

	/**
	 * Called before the master tile's first update tick
	 */
	public void onBeforeFirstTick()
	{
		if(!world.isRemote&&this instanceof IOwnableProperty property)
			DiplomacyHandler.getInstance(world.isRemote).validateProperty(property);
	}

	/**
	 * Cleans up dummy fields, so garbage collector can do its job
	 */
	protected abstract void dummyCleanup();

	@Override
	public void invalidate()
	{
		super.invalidate();
		forceReCacheAABB();
		//Clean up tactile entities
		if(!world.isRemote&&this==master&&this instanceof ITactileListener tactile)
		{
			TactileManager handler = tactile.getTactileHandler();
			if(handler!=null)
				handler.resetEntities();
		}
	}

	@Override
	public void onChunkUnload()
	{
		//Clean up tactile entities
		if(!world.isRemote&&this==master&&this instanceof ITactileListener tactile)
		{
			TactileManager handler = tactile.getTactileHandler();
			if(handler!=null)
				handler.resetEntities();
		}
		super.onChunkUnload();
	}

	/**
	 * Cache the master for faster access
	 *
	 * @return master multiblock TileEntity
	 */
	@Nullable
	@Override
	public T master()
	{
		if(master!=null)
			return master;
		return master = super.master();
	}

	/**
	 * Override <b>THIS</b>.<br>
	 * You <b>CAN NOT</b> override the {@link #update()} method<br>
	 * Called every tick.
	 */
	protected abstract void onUpdate();

	//--- NBT ---//

	public final void updateTileForTime()
	{
		NBTTagCompound nbt = new NBTTagCompound();
		NBTSerialisation.synchroniseFor(this, (tag, tile) -> tag.serializeForTime(tile, nbt, (int)(world.getTotalWorldTime()%1000)));
		sendNBTMessageClient(nbt);
	}

	public final void updateTileForEvent(SyncNBT.SyncEvents event)
	{
		NBTTagCompound nbt = new NBTTagCompound();
		NBTSerialisation.synchroniseFor(this, (tag, tile) -> tag.serializeForEvent(tile, nbt, event));
		sendNBTMessageClient(nbt);
	}


	@Override
	public void readCustomNBT(@Nonnull NBTTagCompound nbt, boolean descPacket)
	{
		super.readCustomNBT(nbt, descPacket);
		if(isDummy())
			return;

		NBTSerialisation.synchroniseFor(this, (tag, tile) -> tag.deserializeAll(tile, nbt, false));
	}

	@Override
	public void writeCustomNBT(@Nonnull NBTTagCompound nbt, boolean descPacket)
	{
		super.writeCustomNBT(nbt, descPacket);
		if(isDummy())
			return;

		NBTSerialisation.synchroniseFor(this, (tag, tile) -> tag.serializeAll(tile, nbt));
	}

	@Override
	public void receiveMessageFromClient(NBTTagCompound message)
	{
		super.receiveMessageFromClient(message);
		if(isDummy())
			return;
		if(!message.hasNoTags())
		{
			NBTSerialisation.synchroniseFor(this, (tag, tile) -> tag.deserializeAll(tile, message, true));
			sendNBTMessageClient(message);
		}
	}

	@Override
	public void receiveMessageFromServer(@Nonnull NBTTagCompound message)
	{
		super.receiveMessageFromServer(message);

		if(isDummy())
			return;
		if(isFullSyncMessage(message))
			readCustomNBT(message, false);
		else if(message.hasKey(KEY_SYNC_AABB))
			forMultiblockBlocks(TileEntityMultiblockIIBase::forceReCacheAABB);

		NBTSerialisation.synchroniseFor(this, (tag, tile) -> tag.deserializeAll(tile, message, true));
	}

	/**
	 * Checks if the message has the "sync all values" tag.<br>
	 * Check before parsing a message to avoid doing the same thing 2 times.
	 */
	protected final boolean isFullSyncMessage(@Nonnull NBTTagCompound message)
	{
		return message.hasKey(KEY_SYNC_ALL_VALUES);
	}

	//--- Inventory & Fluid Handling ---//
	//--- Override if the machine uses fluids or has an inventory ---//

	@Nonnull
	@Override
	protected IFluidTank[] getAccessibleFluidTanks(EnumFacing side)
	{
		return new IFluidTank[0];
	}

	@Override
	@Nonnull
	public NonNullList<ItemStack> getInventory()
	{
		return NonNullList.create();
	}

	@Override
	protected boolean canFillTankFrom(int iTank, EnumFacing side, FluidStack resource)
	{
		return false;
	}

	@Override
	protected boolean canDrainTankFrom(int iTank, EnumFacing side)
	{
		return false;
	}

	//--- Mirroring, Positions, Internal Stuff ---//

	@Override
	public float[] getBlockBounds()
	{
		return new float[]{0, 0, 0, 1, 1, 1};
	}

	/**
	 * @return Whether this multiblock is mirrored (flipped)
	 */
	@Override
	public boolean getIsMirrored()
	{
		return this.mirrored;
	}

	/**
	 * The Mirrored property
	 */
	@Override
	public PropertyBoolInverted getBoolProperty(Class<? extends IUsesBooleanProperty> inf)
	{
		return IEProperties.BOOLEANS[0];
	}


	/**
	 * Copied from {@link blusunrize.immersiveengineering.common.blocks.metal.TileEntityMultiblockMetal}
	 *
	 * @return original block at this position, which was used to create this multiblock
	 */
	@Override
	public ItemStack getOriginalBlock()
	{
		if(pos < 0)
			return ItemStack.EMPTY;
		ItemStack s = ItemStack.EMPTY;
		try
		{
			int blocksPerLevel = structureDimensions[1]*structureDimensions[2];
			int h = (pos/blocksPerLevel);
			int l = (pos%blocksPerLevel/structureDimensions[2]);
			int w = (pos%structureDimensions[2]);
			s = this.multiblock.getStructureManual()[h][l][w];
		} catch(Exception e) {IILogger.info(e);}
		return s.copy();
	}

	@SideOnly(Side.CLIENT)
	@Override
	public AxisAlignedBB getRenderBoundingBox()
	{
		if(!isDummy())
		{
			if(multiblock.isMassiveStructure())
				return INFINITE_EXTENT_AABB;

			BlockPos nullPos = this.getBlockPosForPos(0);
			return new AxisAlignedBB(
					nullPos,
					nullPos.offset(facing,
									structureDimensions[1]).offset(mirrored?facing.rotateYCCW(): facing.rotateY(),
									structureDimensions[2])
							.up(structureDimensions[0])
			);
		}
		return super.getRenderBoundingBox();
	}

	public List<BlockPos> getMultiblockBlocks()
	{
		ArrayList<BlockPos> blocks = new ArrayList<>();
		BlockPos origin = this.getOrigin();

		for(int y = 0; y < structureDimensions[0]; y++)
			for(int l = 0; l < structureDimensions[1]; l++)
				for(int w = 0; w < structureDimensions[2]; w++)
					blocks.add(origin.offset(this.facing, l).offset(this.facing.rotateY(), mirrored?-w: w).add(0, y, 0));

		return blocks;
	}

	/**
	 * @param tileAction action performed for each tile entity of this multiblock
	 */
	public void forMultiblockBlocks(Consumer<T> tileAction)
	{
//		BlockPos origin = getPos().subtract(new Vec3i(offset[0], offset[1], offset[2]));

		for(int i = 0; i < structureDimensions[0]*structureDimensions[1]*structureDimensions[2]; i++)
		{
			TileEntity te = world.getTileEntity(getBlockPosForPos(i));
			if(te!=null&&te.getClass()==this.getClass())
				tileAction.accept((T)te);
		}

/*
		for(int y = 0; y < structureDimensions[0]; y++)
			for(int x = 0; x < structureDimensions[1]; x++)
				for(int z = 0; z < structureDimensions[2]; z++)
				{
					TileEntity te = world.getTileEntity(origin.offset(facing, x).offset(facing.rotateY(), mirrored?-z: z).add(0, y, 0));
					if(te!=null&&te.getClass()==this.getClass())
						tileAction.accept((T)te);
				}*/
	}

	/**
	 * Fix for breaking animation
	 */
	@Override
	public boolean canRenderBreaking()
	{
		return !isDummy();
	}

	//--- Easy Networking/Updating ---//

	/**
	 * Forces update of the master TileEntity on all clients
	 */
	public void forceTileUpdate()
	{
		T master = master();
		if(master!=null)
		{
			//vanilla stuff
			master.markDirty();
			master.markContainingBlockForUpdate(null);

			//II stuff
			NBTTagCompound nbt = new NBTTagCompound();
			master.writeCustomNBT(nbt, false);
			nbt.setBoolean(KEY_SYNC_ALL_VALUES, true);
			master.sendNBTMessageClient(nbt);
		}
	}

	/**
	 * Sends an update message to clients (players) at a point.<br>
	 * Can be used at both client and server.
	 *
	 * @param message to send
	 */
	public void sendNBTMessageClient(NBTTagCompound message)
	{
		if(!message.hasNoTags())
			IIPacketHandler.sendToClient(this, new MessageIITileSync(this, message));
	}

	/**
	 * Sends an update message from client to server
	 *
	 * @param message to send
	 */
	public void sendNBTMessageServer(NBTTagCompound message)
	{
		if(!message.hasNoTags())
			IIPacketHandler.sendToServer(new MessageIITileSync(this, message));
	}

	@Override
	public boolean shouldRefresh(World world, BlockPos pos, IBlockState oldState, IBlockState newState)
	{
		if(world.isBlockLoaded(pos))
			newState = world.getBlockState(pos);

		if(oldState.getBlock()==newState.getBlock()&&oldState.getBlock() instanceof BlockIIMultiblock<?>&&newState.getBlock() instanceof BlockIIMultiblock<?>)
		{
			IProperty<?> type = ((BlockIIMultiblock<?>)oldState.getBlock()).property;
			return oldState.getValue(type)!=newState.getValue(type);
		}
		return true;
	}

	//--- IAdvancedBounds ---//

	/**
	 * Reloads AABBs (and tactiles if this is a tactile listener)
	 */
	public final void forceReCacheAABB()
	{
		this.aabb = null;
		if(this instanceof ITactileListener)
		{
			TactileManager handler = ((ITactileListener)this).getTactileHandler();
			if(handler!=null)
				handler.forceReload();
		}
	}

	@Override
	public List<AxisAlignedBB> getBounds(boolean collision)
	{
		//Use or create AABB cache
		if(pos!=-1&&aabb==null)
			aabb = multiblock.getAABB(pos, getPos(), facing, mirrored);
		return aabb;
	}

	//--- Points of Interest ---//

	/**
	 * Lists POIs that depend on the current tile state.
	 * Use this only for points that can change while the multiblock exists.
	 *
	 * @param poi direct POI type
	 * @return local multiblock positions
	 */
	protected int[] listDynamicPOI(MultiblockPOI poi)
	{
		return new int[0];
	}

	/**
	 * Gets all static and dynamic positions that match a POI type.
	 *
	 * @param poi queried POI type
	 * @return sorted local multiblock positions
	 */
	public final int[] getPOI(MultiblockPOI poi)
	{
		int[] dynamicPOIs = Arrays.stream(MultiblockPOI.values())
				.filter(dynamicPOI -> dynamicPOI.matches(poi))
				.map(this::listDynamicPOI)
				.filter(Objects::nonNull)
				.flatMapToInt(Arrays::stream)
				.toArray();

		return IntStream.concat(Arrays.stream(multiblock.getPointsOfInterest(poi)), Arrays.stream(dynamicPOIs))
				.distinct()
				.sorted()
				.toArray();
	}

	protected final int[] getPOI(String name)
	{
		return multiblock.getPointsOfInterest(name);
	}

	public final boolean isPOI(MultiblockPOI poi)
	{
		return Arrays.binarySearch(getPOI(poi), pos) >= 0;
	}

	public final boolean isPOI(String poi)
	{
		return Arrays.binarySearch(getPOI(poi), pos) >= 0;
	}

	public final BlockPos getPOIPos(String name)
	{
		return getBlockPosForPos(multiblock.getPointOfInterest(name));
	}

	public final BlockPos getPOIPos(MultiblockPOI poi)
	{
		return getBlockPosForPos(getPOI(poi)[0]);
	}

	public final EnumFacing getDirection(String name)
	{
		Rotation rotation = multiblock.getRotation(name);
		if(rotation==null)
			return null;
		return mirrorRotation(rotation).rotate(facing);
	}

	private Rotation mirrorRotation(Rotation rot)
	{
		if(!mirrored)
			return rot;
		if(rot==Rotation.CLOCKWISE_90)
			return Rotation.COUNTERCLOCKWISE_90;
		if(rot==Rotation.COUNTERCLOCKWISE_90)
			return Rotation.CLOCKWISE_90;
		return rot;
	}

	public UUID getUUID()
	{
		if(this.uuid==null)
		{
			UUID uuid = IIUtils.getBlockPosUUID(getPos().add(-offset[0], -offset[1], -offset[2]));
			if(master!=null)
				this.uuid = uuid; //Master exists, so the position is correct
			return uuid;
		}
		return this.uuid;
	}

	public long getTicksExisted()
	{
		return world.getTotalWorldTime()-timestamp;
	}

	//--- IWorldPosProvider ---//

	@Override
	public World getIIWorld()
	{
		return getWorld();
	}

	@Override
	public BlockPos getIIPos()
	{
		return getPos();
	}

	public boolean isValid()
	{
		return !tileEntityInvalid&&hasWorld();
	}


	//--- Data ---//

	public final void onReceive(DataPacket packet, @Nullable EnumFacing side)
	{
		T master = master();
		if(master!=null&&isPOI(MultiblockPOI.DATA_INPUT))
			master.receiveData(packet, pos);
	}

	/**
	 * Called on master when the TE receives data.
	 *
	 * @param packet data received
	 */
	public void receiveData(DataPacket packet, int pos)
	{

	}

	/**
	 * Used to send data easily.
	 *
	 * @param packet data received
	 */
	public void sendData(DataPacket packet, EnumFacing facing, int pos)
	{
		IIDataHandlingUtils.sendPacketAdjacently(packet, world, getBlockPosForPos(pos), facing);
	}

	//--- Client Utils ---//

	@SideOnly(Side.CLIENT)
	protected void spawnParticleAt(String tactileName, String particleName, Vec3d motion)
	{
		Vec3d origin = multiblock.getLocalVector(this, tactileName);
		if(origin!=null)
			ParticleRegistry.spawnParticle(particleName, origin.add(new Vec3d(getPos())), motion, new Vector2f(0, 0));
	}
}
