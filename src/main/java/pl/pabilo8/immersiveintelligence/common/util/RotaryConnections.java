package pl.pabilo8.immersiveintelligence.common.util;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import pl.pabilo8.immersiveintelligence.api.rotary.IRotaryConnector;
import pl.pabilo8.immersiveintelligence.api.rotary.belt.MotorBeltNetwork;
import pl.pabilo8.immersiveintelligence.api.rotary.belt.MotorBeltNetwork.Belt;
import pl.pabilo8.immersiveintelligence.api.rotary.capability.CapabilityRotaryEnergy;
import pl.pabilo8.immersiveintelligence.api.rotary.capability.IRotaryEnergy;
import pl.pabilo8.immersiveintelligence.api.rotary.capability.IRotaryEnergy.RotationSide;
import pl.pabilo8.immersiveintelligence.api.rotary.capability.RotaryStorage;
import pl.pabilo8.immersiveintelligence.api.rotary.value.RotaryPower;

import javax.annotation.Nullable;
import java.util.*;

/**
 * Looks up rotary connections and validates feedback after topology changes.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 10.12.2026
 */
public final class RotaryConnections
{
	private static final Map<World, Changes> WORLDS = new IdentityHashMap<>();

	//--- Ports ---//

	@Nullable
	public static TileEntity getLoadedTile(World world, BlockPos pos)
	{
		if(!world.isBlockLoaded(pos))
			return null;
		TileEntity tile = world.getTileEntity(pos);
		return tile==null||tile.isInvalid()?null: tile;
	}

	@Nullable
	public static IRotaryEnergy getRotaryCapability(@Nullable TileEntity tile, @Nullable EnumFacing side)
	{
		return tile==null||CapabilityRotaryEnergy.ROTARY_ENERGY==null?null: tile.getCapability(CapabilityRotaryEnergy.ROTARY_ENERGY, side);
	}

	@Nullable
	public static IRotaryEnergy getPort(@Nullable TileEntity tile, EnumFacing side, boolean output)
	{
		if(tile instanceof IRotaryConnector)
			return null;
		IRotaryEnergy energy = getRotaryCapability(tile, side);
		if(energy==null)
			return null;
		RotationSide role = energy.getSide(side);
		return (output?role.canOutput(): role.canInput())?energy: null;
	}

	@Nullable
	public static Object getOutputTarget(World world, BlockPos pos, EnumFacing side, IRotaryEnergy source)
	{
		EnumFacing opposite = side.getOpposite();
		TileEntity adjacent = getLoadedTile(world, pos.offset(side));
		if(adjacent instanceof IRotaryConnector)
		{
			IRotaryConnector connector = (IRotaryConnector)adjacent;
			Belt belt = connector.getFacing()==opposite?MotorBeltNetwork.findBelt(connector): null;
			return belt!=null&&belt.isDriver(connector)?belt: null;
		}
		IRotaryEnergy input = getPort(adjacent, opposite, false);
		return input!=null&&input!=source?adjacent: null;
	}

	public static RotaryPower readInput(World world, TileEntity receiver, EnumFacing side, long tick)
	{
		EnumFacing opposite = side.getOpposite();
		TileEntity adjacent = getLoadedTile(world, receiver.getPos().offset(side));
		if(adjacent instanceof IRotaryConnector)
		{
			IRotaryConnector connector = (IRotaryConnector)adjacent;
			Belt belt = connector.getFacing()==opposite?MotorBeltNetwork.findBelt(connector): null;
			return belt!=null?belt.readDriven(connector, tick): RotaryPower.STOPPED;
		}
		IRotaryEnergy output = getPort(adjacent, opposite, true);
		return output!=null?output.readPublishedOutput(opposite, tick, receiver): RotaryPower.STOPPED;
	}

	@Nullable
	public static RotaryPower getPortPower(World world, BlockPos pos, EnumFacing side)
	{
		TileEntity tile = getLoadedTile(world, pos);
		if(tile instanceof IRotaryConnector)
			return null;
		IRotaryEnergy energy = getRotaryCapability(tile, side);
		return energy instanceof RotaryStorage?((RotaryStorage)energy).getPortPower(side, world.getTotalWorldTime()): null;
	}

	//--- Topology Changes ---//

	public static void invalidate(World world)
	{
		if(world!=null&&!world.isRemote)
			WORLDS.computeIfAbsent(world, ignored -> new Changes()).revision++;
	}

	public static void invalidate(World world, BlockPos pos)
	{
		if(isRotaryTile(getLoadedTile(world, pos)))
			invalidate(world);
		else
			for(EnumFacing side : EnumFacing.VALUES)
				if(isRotaryTile(getLoadedTile(world, pos.offset(side))))
				{
					invalidate(world);
					return;
				}
	}

	private static boolean isRotaryTile(@Nullable TileEntity tile)
	{
		if(tile instanceof IRotaryConnector||getRotaryCapability(tile, null)!=null)
			return true;
		for(EnumFacing side : EnumFacing.VALUES)
			if(getRotaryCapability(tile, side)!=null)
				return true;
		return false;
	}

	public static void unload(World world)
	{
		WORLDS.remove(world);
	}

	public static long getRevision(World world)
	{
		Changes changes = WORLDS.get(world);
		return changes==null?0: changes.revision;
	}

	public static void deferBeltBreak(World world, Runnable action)
	{
		WORLDS.computeIfAbsent(world, ignored -> new Changes()).beltBreaks.add(action);
	}

	public static void finishTick(World world)
	{
		Changes changes = WORLDS.get(world);
		if(changes!=null&&!changes.beltBreaks.isEmpty())
		{
			changes.beltBreaks.forEach(Runnable::run);
			changes.beltBreaks.clear();
		}
	}

	//--- Feedback ---//

	public static boolean isBlocked(World world, TileEntity tile, RotaryStorage energy)
	{
		long revision = WORLDS.computeIfAbsent(world, ignored -> new Changes()).revision;
		if(energy.isTopologyCurrent(world, revision))
			return energy.isFeedbackBlocked();

		//Build only the affected component and keep one verdict per device
		Map<IRotaryEnergy, Node> devices = new IdentityHashMap<>();
		Queue<Node> pending = new ArrayDeque<>();
		findNode(devices, pending, tile, energy);
		while(!pending.isEmpty())
		{
			Node node = pending.remove();
			for(EnumFacing side : EnumFacing.VALUES)
			{
				if(getRotaryCapability(node.tile, side)!=node.energy)
					continue;
				RotationSide role = node.energy.getSide(side);
				if(role.canOutput())
					findDependency(world, devices, pending, node, side, true);
				if(role.canInput())
					findDependency(world, devices, pending, node, side, false);
			}
		}

		Set<Node> visited = new HashSet<>();
		List<Node> finished = new ArrayList<>();
		Deque<Node> path = new ArrayDeque<>();
		Deque<Iterator<Node>> steps = new ArrayDeque<>();
		for(Node start : devices.values())
		{
			if(!visited.add(start))
				continue;
			path.push(start);
			steps.push(start.outputs.iterator());
			while(!path.isEmpty())
			{
				Iterator<Node> edges = steps.element();
				if(!edges.hasNext())
				{
					finished.add(path.pop());
					steps.pop();
					continue;
				}
				Node target = edges.next();
				if(visited.add(target))
				{
					path.push(target);
					steps.push(target.outputs.iterator());
				}
			}
		}

		//Walk the reversed edges to identify feedback loops
		visited.clear();
		List<Node> component = new ArrayList<>();
		for(int i = finished.size()-1; i >= 0; i--)
		{
			Node start = finished.get(i);
			if(!visited.add(start))
				continue;
			path.push(start);
			while(!path.isEmpty())
			{
				Node node = path.pop();
				component.add(node);
				for(Node input : node.inputs)
					if(visited.add(input))
						path.push(input);
			}
			boolean cyclic = component.size() > 1||start.inputs.contains(start);
			for(Node node : component)
				if(node.energy instanceof RotaryStorage)
					((RotaryStorage)node.energy).setFeedback(world, revision, cyclic);
			component.clear();
		}
		return energy.isFeedbackBlocked();
	}

	private static void findDependency(World world, Map<IRotaryEnergy, Node> devices, Queue<Node> pending, Node node, EnumFacing side, boolean outgoing)
	{
		EnumFacing otherSide = side.getOpposite();
		TileEntity other = getLoadedTile(world, node.tile.getPos().offset(side));
		boolean viaBelt = other instanceof IRotaryConnector;
		if(viaBelt)
		{
			IRotaryConnector connector = (IRotaryConnector)other;
			Belt belt = connector.getFacing()==otherSide?MotorBeltNetwork.findBelt(connector): null;
			if(belt==null||!(outgoing?belt.isDriver(connector): belt.isDriven(connector)))
				return;
			other = outgoing?belt.getDrivenTile(): belt.getDriverTile();
			otherSide = outgoing?belt.getDrivenSide(): belt.getDriverSide();
		}

		IRotaryEnergy energy = getPort(other, otherSide, !outgoing);
		if(energy==null||!viaBelt&&energy==node.energy)
			return;
		Node neighbour = findNode(devices, pending, other, energy);
		Node source = outgoing?node: neighbour;
		Node target = outgoing?neighbour: node;
		source.outputs.add(target);
		target.inputs.add(source);
	}

	private static Node findNode(Map<IRotaryEnergy, Node> devices, Queue<Node> pending, TileEntity tile, IRotaryEnergy energy)
	{
		return devices.computeIfAbsent(energy, key -> {
			Node node = new Node(tile, key);
			pending.add(node);
			return node;
		});
	}

	private static final class Node
	{
		final TileEntity tile;
		final IRotaryEnergy energy;
		final Set<Node> inputs = new HashSet<>(), outputs = new HashSet<>();

		Node(TileEntity tile, IRotaryEnergy energy)
		{
			this.tile = tile;
			this.energy = energy;
		}
	}

	private static final class Changes
	{
		long revision;
		final List<Runnable> beltBreaks = new ArrayList<>();
	}
}
