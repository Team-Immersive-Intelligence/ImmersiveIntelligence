package pl.pabilo8.immersiveintelligence.api.rotary.belt;

import blusunrize.immersiveengineering.api.energy.wires.ImmersiveNetHandler.Connection;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import pl.pabilo8.immersiveintelligence.api.rotary.IIRotaryUtils;
import pl.pabilo8.immersiveintelligence.api.rotary.IRotaryConnector;
import pl.pabilo8.immersiveintelligence.api.rotary.IRotaryConnector.BeltStatus;
import pl.pabilo8.immersiveintelligence.api.rotary.capability.IRotaryEnergy;
import pl.pabilo8.immersiveintelligence.api.rotary.capability.RotaryStorage;
import pl.pabilo8.immersiveintelligence.api.rotary.value.RotaryPower;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Machines;
import pl.pabilo8.immersiveintelligence.common.util.RotaryConnections;

import javax.annotation.Nullable;
import java.util.Set;

import static blusunrize.immersiveengineering.api.energy.wires.ImmersiveNetHandler.INSTANCE;

/**
 * Stores local connector readings and resolves each belt once per tick.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @updated 10.12.2026
 * @since 31.05.2019
 */
public class MotorBeltNetwork
{
	private float speed, torque;
	@Nullable
	private Belt belt;

	//--- Connections ---//

	@Nullable
	public static Belt findBelt(IRotaryConnector connector)
	{
		World world = connector.getIIWorld();
		Connection link = getConnection(world, connector.getIIPos());
		if(link==null)
			return null;

		TileEntity other = RotaryConnections.getLoadedTile(world, link.end);
		if(!(other instanceof IRotaryConnector))
			return null;
		IRotaryConnector second = (IRotaryConnector)other;
		Connection reverse = getConnection(world, second.getIIPos());
		if(reverse==null||!reverse.end.equals(link.start)||reverse.cableType!=link.cableType)
			return null;

		//Keep the shared transfer at the first endpoint
		if(link.start.compareTo(link.end) > 0)
			return second.getNetwork().getBelt(second, connector, reverse, link);
		return connector.getNetwork().getBelt(connector, second, link, reverse);
	}

	private Belt getBelt(IRotaryConnector first, IRotaryConnector second, Connection connection, Connection reverse)
	{
		EnumFacing firstSide = first.getFacing().getOpposite(), secondSide = second.getFacing().getOpposite();
		World world = first.getIIWorld();
		BlockPos firstPos = first.getIIPos().offset(first.getFacing()), secondPos = second.getIIPos().offset(second.getFacing());
		TileEntity firstTile = RotaryConnections.getLoadedTile(world, firstPos);
		TileEntity secondTile = RotaryConnections.getLoadedTile(world, secondPos);
		IRotaryEnergy firstOutput = RotaryConnections.getPort(firstTile, firstSide, true);
		IRotaryEnergy secondOutput = RotaryConnections.getPort(secondTile, secondSide, true);
		boolean firstAccepts = isLoad(world, firstPos, firstTile, firstSide);
		boolean secondAccepts = isLoad(world, secondPos, secondTile, secondSide);
		if(belt==null||belt.first!=first||belt.second!=second||belt.connection!=connection||belt.reverse!=reverse
				||belt.firstTile!=firstTile||belt.secondTile!=secondTile||belt.firstSide!=firstSide||belt.secondSide!=secondSide
				||belt.firstOutput!=firstOutput||belt.secondOutput!=secondOutput
				||belt.firstAccepts!=firstAccepts||belt.secondAccepts!=secondAccepts)
			belt = new Belt(first, second, connection, reverse, firstTile, secondTile, firstSide, secondSide,
					firstOutput, secondOutput, firstAccepts, secondAccepts);
		belt.checkCompatibility(RotaryConnections.getRevision(world));
		return belt;
	}

	private static boolean isLoad(World world, BlockPos pos, @Nullable TileEntity tile, EnumFacing side)
	{
		return tile==null?world.isBlockLoaded(pos)&&world.getTileEntity(pos)==null: RotaryConnections.getPort(tile, side, false)!=null;
	}

	@Nullable
	private static Connection getConnection(World world, BlockPos pos)
	{
		Set<Connection> connections = INSTANCE.getConnections(world, pos);
		if(connections==null||connections.size()!=1)
			return null;
		Connection connection = connections.iterator().next();
		return connection.cableType instanceof MotorBeltType?connection: null;
	}

	public void update(IRotaryConnector connector)
	{
		World world = connector.getIIWorld();
		long tick = world.getTotalWorldTime();
		Belt connection = findBelt(connector);
		if(connection!=null)
		{
			connection.resolve(tick);
			return;
		}
		belt = null;

		//An unbelted connector follows its source without adding a load
		Connection wire = getConnection(world, connector.getIIPos());
		EnumFacing side = connector.getFacing().getOpposite();
		TileEntity tile = RotaryConnections.getLoadedTile(world, connector.getIIPos().offset(connector.getFacing()));
		IRotaryEnergy source = RotaryConnections.getPort(tile, side, true);
		RotaryPower power = wire==null&&source!=null&&!(source instanceof RotaryStorage&&RotaryConnections.isBlocked(world, tile, (RotaryStorage)source))
				?source.readAvailableOutput(side, tick): RotaryPower.STOPPED;
		connector.receiveBeltPower(power, BeltStatus.NORMAL);
	}

	//--- Readings ---//

	public double getNetworkSpeed()
	{
		return speed;
	}

	public double getNetworkTorque()
	{
		return torque;
	}

	public void setValues(float speed, float torque)
	{
		this.speed = speed;
		this.torque = torque;
	}

	//--- Belt Transfer ---//

	public static final class Belt
	{
		private final IRotaryConnector first, second;
		private final Connection connection, reverse;
		private final TileEntity firstTile, secondTile;
		private final EnumFacing firstSide, secondSide;
		private final IRotaryEnergy firstOutput, secondOutput;
		private final boolean firstAccepts, secondAccepts;
		private boolean compatible;
		private long validatedRevision = Long.MIN_VALUE;
		private long resolvedTick = Long.MIN_VALUE;
		private int overloadTicks;
		private RotaryPower delivered = RotaryPower.STOPPED;

		private Belt(IRotaryConnector first, IRotaryConnector second, Connection connection, Connection reverse,
					 @Nullable TileEntity firstTile, @Nullable TileEntity secondTile, EnumFacing firstSide, EnumFacing secondSide,
					 @Nullable IRotaryEnergy firstOutput, @Nullable IRotaryEnergy secondOutput, boolean firstAccepts, boolean secondAccepts)
		{
			this.first = first;
			this.second = second;
			this.connection = connection;
			this.reverse = reverse;
			this.firstTile = firstTile;
			this.secondTile = secondTile;
			this.firstSide = firstSide;
			this.secondSide = secondSide;
			this.firstOutput = firstOutput;
			this.secondOutput = secondOutput;
			this.firstAccepts = firstAccepts;
			this.secondAccepts = secondAccepts;
		}

		private void checkCompatibility(long revision)
		{
			if(validatedRevision==revision)
				return;
			validatedRevision = revision;
			compatible = IIRotaryUtils.canConnectBelt(first, second, connection.cableType)
					&&first.acceptsWireType(connection.cableType)&&second.acceptsWireType(connection.cableType);
		}

		public boolean isDriver(IRotaryConnector connector)
		{
			return compatible&&(connector==first?firstOutput!=null&&secondOutput==null&&secondAccepts:
					connector==second&&secondOutput!=null&&firstOutput==null&&firstAccepts);
		}

		public boolean isDriven(IRotaryConnector connector)
		{
			return connector==first?isDriver(second): connector==second&&isDriver(first);
		}

		@Nullable
		public TileEntity getDriverTile()
		{
			return isDriver(first)?firstTile: secondTile;
		}

		@Nullable
		public TileEntity getDrivenTile()
		{
			return isDriver(first)?secondTile: firstTile;
		}

		public EnumFacing getDriverSide()
		{
			return isDriver(first)?firstSide: secondSide;
		}

		public EnumFacing getDrivenSide()
		{
			return isDriver(first)?secondSide: firstSide;
		}

		public RotaryPower readDriven(IRotaryConnector connector, long tick)
		{
			if(!isDriven(connector))
				return RotaryPower.STOPPED;
			resolve(tick);
			return delivered;
		}

		private void resolve(long tick)
		{
			if(resolvedTick==tick)
				return;
			if(resolvedTick!=tick-1)
				overloadTicks = 0;
			resolvedTick = tick;
			delivered = RotaryPower.STOPPED;
			RotaryPower driving = RotaryPower.STOPPED;
			boolean firstDrives = isDriver(first);
			IRotaryEnergy source = firstDrives?firstOutput: secondOutput;
			BeltStatus status = BeltStatus.NORMAL;
			if(!compatible)
				status = BeltStatus.INCOMPATIBLE;
			else if(firstOutput!=null&&secondOutput!=null)
				status = BeltStatus.CONFLICT;
			else if(source!=null&&(firstDrives||isDriver(second)))
			{
				IRotaryConnector driver = firstDrives?first: second;
				IRotaryConnector driven = firstDrives?second: first;
				IRotaryEnergy target = RotaryConnections.getPort(getDrivenTile(), getDrivenSide(), false);
				World world = driver.getIIWorld();
				if(isBlocked(world, getDriverTile(), source)||isBlocked(world, getDrivenTile(), target))
					status = BeltStatus.CONFLICT;
				else
				{
					driving = source.readPublishedOutput(getDriverSide(), tick, this);
					RotaryPower converted = driving.gear(driven.getRadius()/driver.getRadius(), 1);
					//Check both ratings before applying the length loss
					if(Math.max(driving.torque, converted.torque) > ((MotorBeltType)connection.cableType).getMaxTorque())
					{
						status = BeltStatus.OVERLOAD;
						if(++overloadTicks==Machines.motorBeltOverloadTicks)
							RotaryConnections.deferBeltBreak(world, () -> driver.snapBelt(firstDrives?connection: reverse));
					}
					delivered = converted.attenuate(1-connection.getBaseLoss());
				}
			}
			if(status!=BeltStatus.OVERLOAD)
				overloadTicks = 0;
			first.receiveBeltPower(firstDrives?driving: delivered, status);
			second.receiveBeltPower(firstDrives?delivered: driving, status);
		}

		private static boolean isBlocked(World world, @Nullable TileEntity tile, @Nullable IRotaryEnergy energy)
		{
			return tile!=null&&energy instanceof RotaryStorage&&RotaryConnections.isBlocked(world, tile, (RotaryStorage)energy);
		}
	}
}
