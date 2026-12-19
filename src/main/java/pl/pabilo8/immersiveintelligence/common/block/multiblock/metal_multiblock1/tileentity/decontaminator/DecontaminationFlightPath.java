package pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.tileentity.decontaminator;

import net.minecraft.entity.Entity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import pl.pabilo8.immersiveintelligence.common.entity.vehicle.EntityDecontaminationDrone;

import java.util.*;

/**
 * Finds clear flight waypoints in loaded chunks for one drone.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 16.12.2026
 */
public class DecontaminationFlightPath
{
	private static final double PASS_HEIGHT = 1.5;
	private static final int LOOKAHEAD_TICKS = 8;
	private final ArrayDeque<Vec3d> path = new ArrayDeque<>();
	private BlockPos destination;
	private int nextSearch;

	//--- Drone Separation ---//

	/**
	 * Selects a collision-free step towards the next waypoint or spray sample.
	 */
	public Vec3d nextStep(EntityDecontaminationDrone drone, Vec3d goal, double speed)
	{
		Vec3d here = drone.getPositionVector();
		Vec3d delta = goal.subtract(here);
		double distance = delta.lengthVector();
		Vec3d step = distance > speed?delta.scale(speed/distance): delta;
		List<EntityDecontaminationDrone> traffic = drone.world.getEntitiesWithinAABB(EntityDecontaminationDrone.class,
				drone.getEntityBoundingBox().grow(5, 3, 5));

		//Find the highest crossing
		EntityDecontaminationDrone below = null;
		for(EntityDecontaminationDrone other : traffic)
		{
			if(other==drone||other.isDead||!passesAbove(drone, other)||!crossing(drone, step, other))
				continue;
			if(below==null||other.posY > below.posY)
				below = other;
		}

		if(below!=null)
		{
			double rise = below.posY+PASS_HEIGHT-here.y;
			if(rise > 0.0001)
			{
				//Climb before crossing
				if(clear(drone, here, here.addVector(0, rise, 0), 3))
					step = new Vec3d(0, Math.min(speed, rise), 0);
				else
				{
					//Pass beneath low ceilings
					step = new Vec3d(below.posZ-here.z, 0, here.x-below.posX).normalize().scale(speed);
					if(!clear(drone, here, here.add(step), 1))
						step = step.scale(-1);
				}
			}
			else if(step.y < rise)
				step = new Vec3d(step.x, rise, step.z);
		}

		//Wait for vertical clearance
		AxisAlignedBB box = drone.getEntityBoundingBox();
		AxisAlignedBB swept = box.expand(step.x, step.y, step.z);
		for(EntityDecontaminationDrone other : traffic)
		{
			if(other==drone||other.isDead)
				continue;
			AxisAlignedBB clearance = other.getEntityBoundingBox().grow(0, PASS_HEIGHT-drone.height, 0);
			if(swept.intersects(clearance)&&!box.intersects(clearance))
				return Vec3d.ZERO;
			if(swept.intersects(other.getEntityBoundingBox())&&!(step.y > 0&&passesAbove(drone, other)))
				return Vec3d.ZERO;
		}
		return clear(drone, here, here.add(step), 1)?step: Vec3d.ZERO;
	}

	private static boolean passesAbove(EntityDecontaminationDrone drone, EntityDecontaminationDrone other)
	{
		//Preserve vertical order
		if(Math.abs(drone.posY-other.posY) >= drone.height)
			return drone.posY > other.posY;
		//Prioritise returning drones
		return drone.returning!=other.returning?other.returning: drone.getEntityId() > other.getEntityId();
	}

	private static boolean crossing(EntityDecontaminationDrone drone, Vec3d step, EntityDecontaminationDrone other)
	{
		double dx = drone.posX-other.posX, dz = drone.posZ-other.posZ;
		double vx = step.x-other.motionX, vz = step.z-other.motionZ;
		double speedSq = vx*vx+vz*vz;
		double time = speedSq < 1e-8?0: MathHelper.clamp(-(dx*vx+dz*vz)/speedSq, 0, LOOKAHEAD_TICKS);
		double margin = (drone.width+other.width)*0.5+0.1;
		return Math.abs(dx+vx*time) < margin&&Math.abs(dz+vz*time) < margin;
	}

	//--- Route Planning ---//

	public Vec3d waypoint(Entity drone, Vec3d goal)
	{
		Vec3d here = drone.getPositionVector();
		if(here.squareDistanceTo(goal) <= 4&&clear(drone, here, goal, 2))
			return goal;
		BlockPos target = new BlockPos(goal);
		if(!target.equals(destination))
		{
			path.clear();
			nextSearch = 0;
			destination = target;
		}

		//Discard reached waypoints
		while(!path.isEmpty()&&here.squareDistanceTo(path.peek()) < 0.06)
			path.pop();
		if(!path.isEmpty())
		{
			Vec3d step = path.peek().subtract(here);
			if(step.lengthSquared() > 1)
				step = step.normalize();
			if(clear(drone, here, here.add(step), 2))
				return path.peek();
			path.clear();
		}

		//Limit repeated searches
		if(drone.ticksExisted < nextSearch)
			return here;
		if(clear(drone, here, goal, 96))
			path.push(goal);
		else
		{
			nextSearch = drone.ticksExisted+20;
			search(drone, here, goal);
		}
		return path.isEmpty()?here: path.peek();
	}

	private void search(Entity drone, Vec3d here, Vec3d goal)
	{
		BlockPos start = new BlockPos(here);
		Map<BlockPos, FlightNode> visited = new HashMap<>();
		PriorityQueue<FlightNode> open = new PriorityQueue<>(Comparator.comparingDouble(n -> n.priority));
		FlightNode first = new FlightNode(start, null, 0, goal);
		open.add(first);
		visited.put(start, first);
		FlightNode best = first;
		for(int nodes = 0; nodes < 512&&!open.isEmpty(); nodes++)
		{
			FlightNode flightNode = open.remove();
			if(visited.get(flightNode.pos)!=flightNode)
				continue;
			Vec3d from = flightNode.parent==null?here: centre(flightNode.pos);
			double distanceSq = from.squareDistanceTo(goal);
			if(distanceSq < centre(best.pos).squareDistanceTo(goal))
				best = flightNode;
			if(distanceSq < 4&&clear(drone, from, goal, 2))
			{
				best = flightNode;
				break;
			}
			for(EnumFacing face : EnumFacing.VALUES)
			{
				BlockPos pos = flightNode.pos.offset(face);
				FlightNode old = visited.get(pos);
				if(old!=null&&old.cost <= flightNode.cost+1)
					continue;
				if(!clear(drone, from, centre(pos), 2))
					continue;
				FlightNode next = new FlightNode(pos, flightNode, flightNode.cost+1, goal);
				visited.put(pos, next);
				open.add(next);
			}
		}

		//Reconstruct the route
		while(best.parent!=null)
		{
			path.push(centre(best.pos));
			best = best.parent;
		}
	}

	private static Vec3d centre(BlockPos pos)
	{
		return new Vec3d(pos).addVector(0.5, 0.1, 0.5);
	}

	//--- Obstacle Clearance ---//

	public static boolean clear(Entity drone, Vec3d from, Vec3d to, double limit)
	{
		Vec3d delta = to.subtract(from);
		double distance = delta.lengthVector();
		if(distance > limit||to.y < 0||to.y+drone.height >= drone.world.getHeight())
			return false;

		//Check short flight segments
		int sections = Math.max(1, MathHelper.ceil(distance));
		Vec3d step = delta.scale(1d/sections);
		AxisAlignedBB box = drone.getEntityBoundingBox().offset(from.x-drone.posX, from.y-drone.posY, from.z-drone.posZ)
				.expand(step.x, step.y, step.z);
		for(int i = 0; i < sections; i++)
		{
			if(!drone.world.isAreaLoaded(new BlockPos(box.minX, box.minY, box.minZ), new BlockPos(box.maxX, box.maxY, box.maxZ))
					||!drone.world.getCollisionBoxes(drone, box).isEmpty())
				return false;
			if(i+1 < sections)
				box = box.offset(step);
		}
		return true;
	}

	private static final class FlightNode
	{
		final BlockPos pos;
		final FlightNode parent;
		final int cost;
		final double priority;

		FlightNode(BlockPos pos, FlightNode parent, int cost, Vec3d goal)
		{
			this.pos = pos;
			this.parent = parent;
			this.cost = cost;
			this.priority = cost+Math.abs(pos.getX()+0.5-goal.x)+Math.abs(pos.getY()+0.1-goal.y)+Math.abs(pos.getZ()+0.5-goal.z);
		}
	}
}
