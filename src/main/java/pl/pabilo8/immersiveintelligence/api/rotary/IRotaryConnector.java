package pl.pabilo8.immersiveintelligence.api.rotary;

import blusunrize.immersiveengineering.api.energy.wires.ImmersiveNetHandler;
import blusunrize.immersiveengineering.api.energy.wires.ImmersiveNetHandler.Connection;
import blusunrize.immersiveengineering.api.energy.wires.WireType;
import blusunrize.immersiveengineering.common.util.Utils;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import pl.pabilo8.immersiveintelligence.api.rotary.belt.MotorBeltNetwork;
import pl.pabilo8.immersiveintelligence.api.rotary.belt.MotorBeltType;
import pl.pabilo8.immersiveintelligence.api.rotary.capability.RotaryStorage;
import pl.pabilo8.immersiveintelligence.api.rotary.value.RotaryPower;
import pl.pabilo8.immersiveintelligence.common.util.IWorldPosProvider;

import javax.annotation.Nonnull;
import java.util.Set;

/**
 * @author Pabilo8 (pabilo@iiteam.net)
 * @updated 10.10.2025
 * @ii-approved 0.3.1
 * @since 26.12.2019
 */
public interface IRotaryConnector extends IWorldPosProvider
{

	//--- Belt Network ---//

	/**
	 * @return the MotorBeltNetwork this rotary connector is connected to.
	 */
	@Nonnull
	MotorBeltNetwork getNetwork();

	/**
	 * Assigns the connector to a belt network.
	 *
	 * @param net the new network for this rotary connector.
	 */
	void setNetwork(@Nonnull MotorBeltNetwork net);

	/**
	 * Called after belt connections or readings change.
	 */
	void onChange();

	/**
	 * @return the rotational energy storage object
	 */
	RotaryStorage getRotaryStorage();

	default BeltStatus getBeltStatus()
	{
		return BeltStatus.NORMAL;
	}

	default void receiveBeltPower(RotaryPower power, BeltStatus status)
	{
		boolean changed = power.applyTo(getRotaryStorage());
		getNetwork().setValues(power.speed, power.torque);
		if(changed)
			onChange();
	}

	default void snapBelt(Connection connection)
	{
		World world = getIIWorld();
		Set<Connection> connections = ImmersiveNetHandler.INSTANCE.getConnections(world, getIIPos());
		if(connections==null||!connections.contains(connection))
			return;
		MotorBeltType belt = (MotorBeltType)connection.cableType;
		BlockPos midpoint = new BlockPos(new Vec3d(connection.start).add(new Vec3d(connection.end).subtract(new Vec3d(connection.start)).scale(0.5)));
		ImmersiveNetHandler.INSTANCE.removeConnection(world, connection);
		Utils.dropStackAtPos(world, midpoint, belt.getBrokenDrop().copy());
		world.playSound(null, midpoint, belt.getBreakSound(), SoundCategory.BLOCKS, 2f, 1f);
	}

	//--- Connections ---//

	/**
	 * @return the face that connects to the adjacent rotary device
	 */
	EnumFacing getFacing();

	/**
	 * @return the axis this rotary connector connects along
	 */
	EnumFacing.Axis getConnectionAxis();

	/**
	 * @return the radius of the rotary connector
	 */
	float getRadius();

	boolean acceptsWireType(WireType type);

	//--- Animation ---//

	/**
	 * @return output speed in D/t
	 */
	double getOutputSpeed();

	/**
	 * Returns the interpolated visual rotation progress.
	 *
	 * @param belt         whether the progress is intended for a connected motor belt
	 * @param partialTicks partial tick time used for interpolation
	 * @return normalized visual rotation progress
	 */
	default float getDisplayedRotationProgress(boolean belt, float partialTicks)
	{
		return 0;
	}

	//--- Belt Status ---//

	enum BeltStatus
	{
		NORMAL, OVERLOAD, CONFLICT, INCOMPATIBLE
	}
}
