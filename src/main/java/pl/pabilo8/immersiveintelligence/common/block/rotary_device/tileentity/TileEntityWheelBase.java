package pl.pabilo8.immersiveintelligence.common.block.rotary_device.tileentity;

import blusunrize.immersiveengineering.api.energy.wires.ImmersiveNetHandler;
import blusunrize.immersiveengineering.api.energy.wires.ImmersiveNetHandler.Connection;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import pl.pabilo8.immersiveintelligence.api.rotary.belt.MotorBeltType;
import pl.pabilo8.immersiveintelligence.api.rotary.value.RotaryPower;
import pl.pabilo8.immersiveintelligence.client.util.carversound.ConditionCompoundSound;
import pl.pabilo8.immersiveintelligence.common.util.RotaryConnections;
import pl.pabilo8.immersiveintelligence.common.util.block.IIBlockInterfaces.ICustomBlockBounds;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT.SyncEvents;
import pl.pabilo8.immersiveintelligence.common.util.raytracer.AxisAlignedFacingBB;
import pl.pabilo8.immersiveintelligence.common.util.tile.TileEntityIIDirectional.FacingLimitation;
import pl.pabilo8.immersiveintelligence.common.util.tile.TileEntityIIDirectional.FacingSettings;

import javax.annotation.Nonnull;
import java.util.Set;

import static net.minecraft.block.Block.FULL_BLOCK_AABB;

/**
 * @author Pabilo8 (pabilo@iiteam.net)
 * @updated 20.07.2026
 * @ii-approved 0.3.1
 * @since 29.12.2019
 */
public abstract class TileEntityWheelBase extends TileEntityMechanicalConnectable implements ICustomBlockBounds
{
	private static final FacingSettings FACING_SETTINGS = new FacingSettings(FacingLimitation.HORIZONTAL_TOWARDS_CLICKED);
	@SideOnly(Side.CLIENT)
	private ConditionCompoundSound<TileEntityMechanicalConnectable> loopSound;

	private AxisAlignedFacingBB bounds;
	private RotaryPower lastSyncedPower;
	@SyncNBT(time = 0, events = SyncEvents.TILE_ENERGY_CHANGED)
	public BeltStatus beltStatus = BeltStatus.NORMAL;

	//--- Handling ---//

	@Override
	public void update()
	{
		super.update();
		if(world.isRemote)
			updateSound();
	}

	@SideOnly(Side.CLIENT)
	private void updateSound()
	{
		//Stop idle belt sounds
		if(limitType==null||getNetwork().getNetworkSpeed() <= 0)
		{
			if(loopSound!=null)
				loopSound.forceStop();
			loopSound = null;
			return;
		}

		//Start the belt loop
		if(loopSound==null)
		{
			Set<Connection> connections = ImmersiveNetHandler.INSTANCE.getConnections(world, pos);
			if(connections==null)
				return;

			for(Connection connection : connections)
			{
				if(!(connection.cableType instanceof MotorBeltType))
					continue;
				loopSound = new ConditionCompoundSound<>(((MotorBeltType)connection.cableType).getLoopSound(),
						new Vec3d(pos).addVector(0.5, 0.5, 0.5), this, o -> !o.isInvalid()&&o.getNetwork().getNetworkSpeed() > 1);
				break;
			}

		}
		else
			loopSound.setPitch(((float)MathHelper.clamp(getNetwork().getNetworkSpeed()/80f, 0, 2)));
	}

	//--- Belt Network ---//

	@Override
	public void receiveBeltPower(RotaryPower power, BeltStatus status)
	{
		power.applyTo(energy);
		beltNetwork.setValues(power.speed, power.torque);
		boolean warningChanged = beltStatus!=status;
		beltStatus = status;
		if(warningChanged||lastSyncedPower==null||!power.equals(lastSyncedPower)
				&&(power==RotaryPower.STOPPED||world.getTotalWorldTime()%5==0))
		{
			lastSyncedPower = power;
			onChange();
		}
	}

	@Override
	public BeltStatus getBeltStatus()
	{
		return beltStatus;
	}

	@Override
	public void onConnectivityUpdate(BlockPos pos, int dimension)
	{
		super.onConnectivityUpdate(pos, dimension);
		if(!world.isRemote)
			RotaryConnections.invalidate(world);
	}

	@Override
	public Vec3d getConnectionOffset(Connection con)
	{
		return new Vec3d(0.5, 0.5, 0.5);
	}

	@Override
	public Axis getConnectionAxis()
	{
		if(facing.getAxis()==Axis.Y)
			return Axis.Y;
		return facing.rotateY().getAxis();
	}

	//--- Animation ---//

	@Override
	public double getOutputSpeed()
	{
		return getNetwork().getNetworkSpeed();
	}

	@Override
	public float getDisplayedRotationProgress(boolean belt, float partialTicks)
	{
		double rotation = prevRotations+(rotations-prevRotations)*partialTicks;
		double maximum = belt?getBeltRotationMaximum(): 1d;
		double progress = rotation%maximum;
		return (float)((progress < 0?progress+maximum: progress)/maximum);
	}

	private double getBeltRotationMaximum()
	{
		Set<Connection> connections = ImmersiveNetHandler.INSTANCE.getConnections(world, pos);
		if(connections!=null)
			for(Connection connection : connections)
				if(connection.cableType instanceof MotorBeltType&&world.isBlockLoaded(connection.end))
				{
					TileEntity other = world.getTileEntity(connection.end);
					if(!(other instanceof TileEntityWheelBase))
						return 1d;
					double x = connection.end.getX()-connection.start.getX();
					double y = connection.end.getY()-connection.start.getY();
					double z = connection.end.getZ()-connection.start.getZ();
					double otherRadius = ((TileEntityWheelBase)other).getRadius();
					double radiusDelta = (getRadius()-otherRadius)/16d;
					double beltLength = 2*Math.sqrt(x*x+y*y+z*z+radiusDelta*radiusDelta)
							+Math.PI*(getRadius()+otherRadius+2)/16d;
					return beltLength/(2*Math.PI*getRadius()/16d);
				}
		return 1d;
	}

	//--- Placement ---//

	@Nonnull
	@Override
	public FacingSettings getFacingSettings()
	{
		return FACING_SETTINGS;
	}

	@Nonnull
	@Override
	public AxisAlignedBB getBoundingBox()
	{
		if(facing.getAxis()==Axis.Y)
			return FULL_BLOCK_AABB;
		if(bounds==null)
		{
			float radius = getRadius()/16f;
			float min = .5f-radius, max = .5f+radius;
			bounds = new AxisAlignedFacingBB(min, min, 0, max, max, .625);
		}
		return bounds.getFacing(facing, false);
	}
}
