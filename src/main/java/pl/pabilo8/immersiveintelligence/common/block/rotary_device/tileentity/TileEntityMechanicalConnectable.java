package pl.pabilo8.immersiveintelligence.common.block.rotary_device.tileentity;

import blusunrize.immersiveengineering.api.TargetingInfo;
import blusunrize.immersiveengineering.api.energy.wires.IImmersiveConnectable;
import blusunrize.immersiveengineering.api.energy.wires.ImmersiveNetHandler;
import blusunrize.immersiveengineering.api.energy.wires.ImmersiveNetHandler.Connection;
import blusunrize.immersiveengineering.api.energy.wires.WireType;
import blusunrize.immersiveengineering.client.models.IOBJModelCallback;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IHammerInteraction;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.Vec3i;
import net.minecraftforge.common.capabilities.Capability;
import pl.pabilo8.immersiveintelligence.ImmersiveIntelligence;
import pl.pabilo8.immersiveintelligence.api.rotary.IIRotaryUtils;
import pl.pabilo8.immersiveintelligence.api.rotary.IRotaryConnector;
import pl.pabilo8.immersiveintelligence.api.rotary.belt.MotorBeltNetwork;
import pl.pabilo8.immersiveintelligence.api.rotary.belt.MotorBeltType;
import pl.pabilo8.immersiveintelligence.api.rotary.capability.CapabilityRotaryEnergy;
import pl.pabilo8.immersiveintelligence.api.rotary.capability.RotaryStorage;
import pl.pabilo8.immersiveintelligence.common.util.RotaryConnections;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT.SyncEvents;
import pl.pabilo8.immersiveintelligence.common.util.tile.TileEntityIIDirectionalConnectable;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Set;

/**
 * @author Pabilo8 (pabilo@iiteam.net)
 * @updated 08.12.2026
 * @ii-approved 0.3.1
 * @since 29.12.2019
 */
public abstract class TileEntityMechanicalConnectable extends TileEntityIIDirectionalConnectable implements IRotaryConnector, ITickable,
		IHammerInteraction, IOBJModelCallback<IBlockState>
{
	@SyncNBT(events = SyncEvents.TILE_ENERGY_CHANGED)
	public RotaryStorage energy = new RotaryStorage()
	{
		@Override
		public RotationSide getSide(@Nullable EnumFacing facing)
		{
			return facing==getFacing()||facing==null?RotationSide.BOTH: RotationSide.NONE;
		}

		@Override
		public float getOutputRotationSpeed()
		{
			return (float)getNetwork().getNetworkSpeed();
		}

		@Override
		public float getOutputTorque()
		{
			return (float)getNetwork().getNetworkTorque();
		}

		@Override
		public NBTTagCompound serializeNBT()
		{
			NBTTagCompound nbt = super.serializeNBT();
			nbt.setFloat("speed_network", (float)getNetwork().getNetworkSpeed());
			nbt.setFloat("torque_network", (float)getNetwork().getNetworkTorque());
			return nbt;
		}

		@Override
		public void deserializeNBT(NBTTagCompound nbt)
		{
			super.deserializeNBT(nbt);
			getNetwork().setValues(nbt.getFloat("speed_network"), nbt.getFloat("torque_network"));
		}
	};
	@Nonnull
	protected MotorBeltNetwork beltNetwork = new MotorBeltNetwork();
	protected double prevRotations, rotations;

	//--- Handling ---//

	@Override
	public void update()
	{
		if(!hasWorld())
			return;

		if(world.isRemote)
		{
			prevRotations = rotations;
			rotations += getOutputSpeed()/360d;
		}
		else
			beltNetwork.update(this);
	}

	@Override
	public void invalidate()
	{
		Set<Connection> connections = ImmersiveNetHandler.INSTANCE.getConnections(world, pos);
		if(connections!=null)
			connections.forEach(ImmersiveIntelligence.proxy::onMechanicalConnectorRemoved);
		super.invalidate();
	}

	//--- Capabilities ---//

	@Override
	public boolean hasCapability(@Nonnull Capability<?> capability, @Nullable EnumFacing facing)
	{
		if(capability==CapabilityRotaryEnergy.ROTARY_ENERGY)
			if(facing==null||facing==getFacing())
				return true;
		return super.hasCapability(capability, facing);
	}

	@Nonnull
	@Override
	public <T> T getCapability(@Nonnull Capability<T> capability, @Nullable EnumFacing facing)
	{
		if(capability==CapabilityRotaryEnergy.ROTARY_ENERGY)
			if(facing==null||facing==getFacing())
				return (T)energy;
		return super.getCapability(capability, facing);
	}

	//--- IRotaryConnector ---//

	@Override
	public RotaryStorage getRotaryStorage()
	{
		return energy;
	}

	@Nonnull
	@Override
	public MotorBeltNetwork getNetwork()
	{
		return beltNetwork;
	}

	@Override
	public void setNetwork(@Nonnull MotorBeltNetwork net)
	{
		beltNetwork = net;
	}

	@Override
	public void onChange()
	{
		updateTileForEvent(SyncEvents.TILE_ENERGY_CHANGED);
	}

	//--- Belt Connections ---//

	@Override
	public boolean isRelay()
	{
		return false;
	}

	@Override
	public boolean canConnectCable(WireType cableType, TargetingInfo target, Vec3i offset)
	{
		if(!IIRotaryUtils.isMotorBelt(cableType))
			return false;
		return super.canConnectCable(cableType, target, offset);
	}

	@Override
	public void connectCable(WireType cableType, TargetingInfo target, IImmersiveConnectable other)
	{
		super.connectCable(cableType, target, other);
		if(!world.isRemote)
			RotaryConnections.invalidate(world);
	}

	@Override
	public void removeCable(@Nullable ImmersiveNetHandler.Connection connection)
	{
		super.removeCable(connection);
		if(!world.isRemote)
			RotaryConnections.invalidate(world);
		ImmersiveIntelligence.proxy.onMechanicalConnectorRemoved(connection);
	}

	//--- Belt Damage ---//

	@Override
	public float getDamageAmount(Entity e, Connection c)
	{
		if(c.cableType instanceof MotorBeltType)
			return (float)beltNetwork.getNetworkTorque()/4f;
		return super.getDamageAmount(e, c);
	}

	@Override
	public void processDamage(Entity e, float amount, Connection c)
	{

	}

	@Override
	protected float getBaseDamage(Connection c)
	{
		return 10;
	}

	//--- IHammerInteraction ---//

	@Override
	public boolean hammerUseSide(@Nonnull EnumFacing side, @Nonnull EntityPlayer player, float hitX, float hitY, float hitZ)
	{
		onChange();
		this.markContainingBlockForUpdate(null);
		world.addBlockEvent(getPos(), this.getBlockType(), 254, 0);
		return true;
	}
}
