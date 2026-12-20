package pl.pabilo8.immersiveintelligence.common.block.rotary_device.tileentity;

import blusunrize.immersiveengineering.api.energy.IRotationAcceptor;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IDirectionalTile;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IHammerInteraction;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.capabilities.Capability;
import pl.pabilo8.immersiveintelligence.api.rotary.IIRotaryUtils;
import pl.pabilo8.immersiveintelligence.api.rotary.capability.CapabilityRotaryEnergy;
import pl.pabilo8.immersiveintelligence.api.rotary.capability.IRotaryEnergy;
import pl.pabilo8.immersiveintelligence.api.rotary.capability.RotaryStorage;
import pl.pabilo8.immersiveintelligence.api.rotary.value.RotaryManager;
import pl.pabilo8.immersiveintelligence.api.rotary.value.RotaryPower;
import pl.pabilo8.immersiveintelligence.common.util.RotaryConnections;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT.SyncEvents;
import pl.pabilo8.immersiveintelligence.common.util.tile.TileEntityIIBase;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Map.Entry;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

/**
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 29.12.2019
 */
public class TileEntityTransmissionBox extends TileEntityIIBase implements ITickable, IRotationAcceptor, IDirectionalTile, IHammerInteraction
{
	@Deprecated
	public int tick = 0;
	private RotaryPower external = RotaryPower.STOPPED;
	private long externalTick = Long.MIN_VALUE;
	private final RotaryPower[] pushed = {RotaryPower.STOPPED, RotaryPower.STOPPED};
	private final long[] pushedTicks = {Long.MIN_VALUE, Long.MIN_VALUE};
	private final TileEntity[] pushSources = new TileEntity[2];
	EnumFacing facing = EnumFacing.NORTH;
	@SyncNBT(name = "energy", time = 0, events = SyncEvents.TILE_ENERGY_CHANGED)
	public RotaryManager rotary = new RotaryManager(this, new RotaryStorage()
	{
		@Override
		public RotationSide getSide(@Nullable EnumFacing facing)
		{
			return facing==getFacing().getOpposite()?RotationSide.OUTPUT: facing==getFacing()?RotationSide.INPUT: RotationSide.NONE;
		}

		@Override
		public RotaryPower transmitRotaryPower(RotaryPower input)
		{
			if(input!=RotaryPower.STOPPED)
				return input;
			TileEntity neighbour = getNeighbour(facing);
			if(neighbour==null||RotaryConnections.getRotaryCapability(neighbour, facing.getOpposite())!=null)
				return RotaryPower.STOPPED;
			for(Entry<Predicate<TileEntity>, BiConsumer<TileEntityTransmissionBox, TileEntity>> entry : IIRotaryUtils.TORQUE_TILES.entrySet())
			{
				if(!entry.getKey().test(neighbour))
					continue;

				RotaryPower previous = RotaryPower.input(this);
				RotaryPower.STOPPED.applyTo(this);
				tick = 0;
				entry.getValue().accept(TileEntityTransmissionBox.this, neighbour);
				if(tick > 0)
					sampleExternalPower(RotaryPower.input(this));
				previous.applyTo(this);
				break;
			}
			long tick = world.getTotalWorldTime();
			if(externalTick==tick)
				return external;
			int slot = (int)((tick-1)&1);
			return pushedTicks[slot]==tick-1&&pushSources[slot]==neighbour?pushed[slot]: RotaryPower.STOPPED;
		}

		@Override
		public void receiveRotaryPower(@Nullable RotaryPower input, RotaryPower output)
		{
			output.applyTo(this);
			rotary.syncIfChanged();

			EnumFacing out = facing.getOpposite();
			TileEntity neighbour = getNeighbour(out);
			if(neighbour instanceof IRotationAcceptor&&output!=RotaryPower.STOPPED
					&&RotaryConnections.getRotaryCapability(neighbour, out.getOpposite())==null
					&&RotaryConnections.getRotaryCapability(neighbour, null)==null)
				((IRotationAcceptor)neighbour).inputRotation(IIRotaryUtils.IIToIE(getEnergy()), out);
		}
	}, () -> updateTileForEvent(SyncEvents.TILE_ENERGY_CHANGED));

	//--- Handling ---//

	@Override
	public void update()
	{
		if(hasWorld()&&!world.isRemote)
		{
			RotaryPower input = rotary.readInputs();
			rotary.publishOutput(input, rotary.getStorage().transmitRotaryPower(input));
		}
	}

	//--- Capabilities ---//

	@Override
	public boolean hasCapability(@Nonnull Capability<?> capability, @Nullable EnumFacing facing)
	{
		if(capability==CapabilityRotaryEnergy.ROTARY_ENERGY&&(facing==null||rotary.getStorage().getSide(facing)!=IRotaryEnergy.RotationSide.NONE))
			return true;
		return super.hasCapability(capability, facing);
	}

	@Nonnull
	@Override
	public <T> T getCapability(@Nonnull Capability<T> capability, @Nullable EnumFacing facing)
	{
		if(capability==CapabilityRotaryEnergy.ROTARY_ENERGY)
			if(facing==null||rotary.getStorage().getSide(facing)!=IRotaryEnergy.RotationSide.NONE)
				return (T)rotary.getStorage();
		return super.getCapability(capability, facing);
	}

	//--- IE Rotation ---//

	@Override
	public void inputRotation(double rotation, @Nonnull EnumFacing side)
	{
		if(!hasWorld()||world.isRemote||side!=facing.getOpposite())
			return;
		TileEntity source = getNeighbour(facing);
		if(source!=null&&RotaryConnections.getRotaryCapability(source, facing.getOpposite())==null)
		{
			long tick = world.getTotalWorldTime();
			int slot = (int)(tick&1);
			pushedTicks[slot] = tick;
			pushed[slot] = IIRotaryUtils.readIERotation(rotation, source);
			pushSources[slot] = source;
		}
	}

	public void sampleExternalPower(RotaryPower power)
	{
		external = power;
		externalTick = world.getTotalWorldTime();
	}

	private TileEntity getNeighbour(EnumFacing side)
	{
		BlockPos adjacent = pos.offset(side);
		return world.isBlockLoaded(adjacent)?world.getTileEntity(adjacent): null;
	}

	//--- IDirectionalTile ---//

	@Nonnull
	@Override
	public EnumFacing getFacing()
	{
		return facing;
	}

	@Override
	public void setFacing(@Nonnull EnumFacing facing)
	{
		this.facing = facing;
		externalTick = Long.MIN_VALUE;
		pushedTicks[0] = pushedTicks[1] = Long.MIN_VALUE;
		pushSources[0] = pushSources[1] = null;
		if(hasWorld()&&!world.isRemote)
			RotaryConnections.invalidate(world);
	}

	@Override
	public int getFacingLimitation()
	{
		return 0;
	}

	@Override
	public boolean mirrorFacingOnPlacement(@Nonnull EntityLivingBase placer)
	{
		return true;
	}

	@Override
	public boolean canHammerRotate(@Nonnull EnumFacing side, float hitX, float hitY, float hitZ, @Nonnull EntityLivingBase entity)
	{
		return true;
	}

	@Override
	public boolean canRotate(@Nonnull EnumFacing axis)
	{
		return true;
	}

	//--- IHammerInteraction ---//

	@Override
	public boolean hammerUseSide(@Nonnull EnumFacing side, @Nonnull EntityPlayer player, float hitX, float hitY, float hitZ)
	{
		return false;
	}

	//--- NBT ---//

	@Override
	public void readCustomNBT(@Nonnull NBTTagCompound nbt, boolean descPacket)
	{
		super.readCustomNBT(nbt, descPacket);
		facing = EnumFacing.getFront(nbt.getInteger("facing"));
	}

	@Override
	public void writeCustomNBT(@Nonnull NBTTagCompound nbt, boolean descPacket)
	{
		super.writeCustomNBT(nbt, descPacket);
		nbt.setInteger("facing", facing.ordinal());
	}

	@Override
	public void receiveMessageFromClient(@Nonnull NBTTagCompound message)
	{
		//Keep rotary readings server-side
	}
}
