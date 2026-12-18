package pl.pabilo8.immersiveintelligence.common.util;

import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fluids.Fluid;
import pl.pabilo8.immersiveintelligence.api.DecontaminatorHandler;

import javax.annotation.Nullable;
import java.util.*;
import java.util.function.Predicate;

/**
 * Selects loaded surface blocks and checks clearance for straight spray passes.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 16.12.2026
 */
public class DecontaminatorEffectMatrix extends TerrainVisibilityMatrix
{
	private final List<BlockPos> columns = new ArrayList<>();
	private final int[] starts = new int[4];
	private final Map<Fluid, int[]> cursors = new HashMap<>();
	private final int radius;

	public DecontaminatorEffectMatrix(int radius)
	{
		this.radius = Math.max(0, radius);
		for(int x = -this.radius; x <= this.radius; x++)
			for(int z = -this.radius; z <= this.radius; z++)
				if(x*x+z*z <= this.radius*this.radius)
					columns.add(new BlockPos(x, 0, z));

		double centre = this.radius/2d;
		columns.sort(Comparator.comparingInt((BlockPos pos) -> quadrant(pos.getX(), pos.getZ()))
				.thenComparingDouble(pos -> pos.distanceSq(pos.getX() < 0?-centre: centre, 0, pos.getZ() < 0?-centre: centre)));
		for(int i = 0; i < columns.size(); i++)
		{
			BlockPos pos = columns.get(i);
			int area = quadrant(pos.getX(), pos.getZ());
			if(area < 3)
				starts[area+1] = i+1;
		}
	}

	// Each exit covers the quadrant clockwise from its outward direction (S, W, N, E).
	private static int quadrant(int x, int z)
	{
		if(x < 0)
			return z > 0?0: 1;
		if(x > 0)
			return z < 0?2: 3;
		return z >= 0?0: 2;
	}

	/**
	 * Scans from the centre of the home quadrant. Continue on the next tick if the survey is incomplete.
	 */
	@Nullable
	public SprayLine getTarget(World world, BlockPos base, Fluid fluid, int home, Predicate<BlockPos> reserved)
	{
		int[] offsets = cursors.computeIfAbsent(fluid, key -> new int[4]);
		int end = Math.min(offsets[home]+48, columns.size());
		while(offsets[home] < end)
		{
			BlockPos offset = columns.get((starts[home]+offsets[home]++)%columns.size());
			BlockPos column = base.add(offset);
			if(!world.isBlockLoaded(column))
				continue;
			BlockPos surface = world.getHeight(column);
			if(world.isAirBlock(surface))
				surface = surface.down();
			if(!eligible(world, surface, fluid, reserved))
				continue;
			int hover = hoverHeight(world, surface);
			if(hover==0)
				continue;
			offsets[home] = 0;
			return planLine(world, base, surface, fluid, quadrant(offset.getX(), offset.getZ()), hover, reserved);
		}
		if(offsets[home]==columns.size())
			offsets[home] = 0;
		return null;
	}

	public boolean isSearching(Fluid fluid, int home)
	{
		int[] offsets = cursors.get(fluid);
		return offsets!=null&&offsets[home]!=0;
	}

	private SprayLine planLine(World world, BlockPos base, BlockPos surface, Fluid fluid, int area, int hover,
							   Predicate<BlockPos> reserved)
	{
		SprayLine longest = new SprayLine(surface, EnumFacing.EAST, 1, hover);
		for(EnumFacing direction : EnumFacing.Plane.HORIZONTAL)
		{
			int length = 1;
			for(; length < 4; length++)
			{
				BlockPos next = surface.offset(direction, length);
				int dx = next.getX()-base.getX(), dz = next.getZ()-base.getZ();
				if(dx*dx+dz*dz > radius*radius||quadrant(dx, dz)!=area||!eligible(world, next, fluid, reserved)
						||!canSpray(world, next, hover))
					break;
			}
			if(length > longest.length)
				longest = new SprayLine(surface, direction, length, hover);
		}
		return longest;
	}

	private boolean eligible(World world, BlockPos pos, Fluid fluid, Predicate<BlockPos> reserved)
	{
		return pos.getY() >= 0&&!reserved.test(pos)&&world.isBlockLoaded(pos)&&!world.isAirBlock(pos)
				&&DecontaminatorHandler.getTreatment(world, pos, fluid)!=null;
	}

	public int hoverHeight(World world, BlockPos target)
	{
		for(int height = 2; height <= 5; height++)
			if(canSpray(world, target, height))
				return height;
		return 0;
	}

	/**
	 * Checks that a drone can move across the surface column and spray straight down.
	 */
	public boolean canSpray(World world, BlockPos target, int height)
	{
		if(height < 2||height > 5||!world.isBlockLoaded(target))
			return false;
		Vec3d origin = new Vec3d(target).addVector(0.5, 1.01, 0.5);
		Vec3d hover = new Vec3d(target).addVector(0.5, 1+height, 0.5);
		AxisAlignedBB clearance = new AxisAlignedBB(hover.x-1.2, hover.y, hover.z-1.2,
				hover.x+1.2, hover.y+0.8, hover.z+1.2);
		if(hover.y+0.8 >= world.getHeight()
				||!world.isAreaLoaded(new BlockPos(clearance.minX, clearance.minY, clearance.minZ),
				new BlockPos(clearance.maxX, clearance.maxY, clearance.maxZ)))
			return false;

		update(world, origin, new AxisAlignedBB(target.up(), target.up(7).add(1, 0, 1)));
		return isVisible(hover)&&world.getCollisionBoxes(null, clearance).isEmpty()
				&&world.rayTraceBlocks(origin, hover, false, true, false)==null;
	}

	public static final class SprayLine
	{
		public final BlockPos first;
		public final EnumFacing direction;
		public final int length, height;

		public SprayLine(BlockPos first, EnumFacing direction, int length, int height)
		{
			this.first = first;
			this.direction = direction;
			this.length = length;
			this.height = height;
		}
	}
}
