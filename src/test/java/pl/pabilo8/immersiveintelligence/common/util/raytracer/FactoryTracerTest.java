package pl.pabilo8.immersiveintelligence.common.util.raytracer;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.junit.jupiter.api.Test;
import pl.pabilo8.immersiveintelligence.test.GameTestWorld;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 21.12.2026
 */
class FactoryTracerTest extends GameTestWorld
{
	@Test
	void stopsAtTheBlockBetweenVehicleHits()
	{
		World world = mock(World.class);
		BlockPos wall = new BlockPos(2, 0, 0);
		AxisAlignedBB wallBounds = new AxisAlignedBB(wall);
		IBlockState air = mock(IBlockState.class);
		IBlockState solid = mock(IBlockState.class);
		when(world.getBlockState(any(BlockPos.class))).thenReturn(air);
		when(world.getBlockState(wall)).thenReturn(solid);
		when(solid.getCollisionBoundingBox(world, wall)).thenReturn(wallBounds);
		when(solid.collisionRayTrace(any(), any(), any(), any())).thenAnswer(invocation -> {
			RayTraceResult hit = wallBounds.calculateIntercept(invocation.getArgument(2), invocation.getArgument(3));
			return hit==null?null: new RayTraceResult(hit.hitVec, hit.sideHit, wall);
		});

		RayTraceResult inFront = new RayTraceResult(mock(Entity.class), new Vec3d(1.95, 0.5, 0.5));
		RayTraceResult behind = new RayTraceResult(mock(Entity.class), new Vec3d(2.1, 0.5, 0.5));
		List<RayTraceResult> visited = new ArrayList<>();
		RayTraceResult stop = FactoryTracer.create(new AxisAlignedBB(-0.5, -0.5, -0.5, 0.5, 0.5, 0.5))
				.stepTrace(world, new Vec3d(0.125, 0.5, 0.5), new Vec3d(3.625, 0.5, 0.5),
						Arrays.asList(inFront, behind), entity -> false, hit -> {
							visited.add(hit);
							return hit.typeOfHit==RayTraceResult.Type.BLOCK;
						});

		assertNotNull(stop);
		assertEquals(wall, stop.getBlockPos());
		assertEquals(Arrays.asList(inFront, stop), visited);
	}
}
