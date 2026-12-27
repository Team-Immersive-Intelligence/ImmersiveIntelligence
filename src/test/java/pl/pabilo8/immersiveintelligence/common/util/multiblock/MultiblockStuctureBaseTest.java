package pl.pabilo8.immersiveintelligence.common.util.multiblock;

import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.util.MultiblockLocalFacing;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.util.MultiblockPOI;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests multiblock positions, local faces and point of interest groups.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 09.08.2026
 */
class MultiblockStuctureBaseTest
{
	@Test
	void testLocalFaces()
	{
		for(EnumFacing facing : EnumFacing.Plane.HORIZONTAL)
			for(boolean mirrored : new boolean[]{false, true})
			{
				assertEquals(facing, MultiblockLocalFacing.NONE.apply(facing, mirrored));
				assertEquals(facing.getOpposite(), MultiblockLocalFacing.CLOCKWISE_180.apply(facing, mirrored));
				assertEquals(mirrored?facing.rotateYCCW(): facing.rotateY(), MultiblockLocalFacing.CLOCKWISE_90.apply(facing, mirrored));
				assertEquals(mirrored?facing.rotateY(): facing.rotateYCCW(), MultiblockLocalFacing.COUNTERCLOCKWISE_90.apply(facing, mirrored));
				assertEquals(EnumFacing.UP, MultiblockLocalFacing.UP.apply(facing, mirrored));
				assertEquals(EnumFacing.DOWN, MultiblockLocalFacing.DOWN.apply(facing, mirrored));
			}
	}

	@Test
	void testAlternateTriggerKeepsAnchor()
	{
		TestMultiblock multiblock = new TestMultiblock();
		multiblock.offset = new BlockPos(1, 2, 1);
		BlockPos anchor = new BlockPos(10, 64, -20);
		BlockPos trigger = new BlockPos(3, 1, 4);
		for(EnumFacing facing : EnumFacing.Plane.HORIZONTAL)
		{
			BlockPos centre = anchor.offset(facing, 3).down();
			assertEquals(anchor, multiblock.getAnchor(centre.offset(facing.rotateY(), 2), trigger, facing, false));
			assertEquals(anchor, multiblock.getAnchor(centre.offset(facing.rotateYCCW(), 2), trigger, facing, true));
		}
	}

	@Test
	void testParentPOIAppliesToChildren()
	{
		TestMultiblock multiblock = new TestMultiblock();
		multiblock.definePOI(MultiblockPOI.DATA, 6);

		assertArrayEquals(new int[]{6}, multiblock.getPointsOfInterest(MultiblockPOI.DATA));
		assertArrayEquals(new int[]{6}, multiblock.getPointsOfInterest(MultiblockPOI.DATA_INPUT));
		assertArrayEquals(new int[]{6}, multiblock.getPointsOfInterest(MultiblockPOI.DATA_OUTPUT));
	}

	@Test
	void testChildPOIAppliesToParentButNotSibling()
	{
		TestMultiblock multiblock = new TestMultiblock();
		multiblock.definePOI(MultiblockPOI.DATA_INPUT, 3);

		assertArrayEquals(new int[]{3}, multiblock.getPointsOfInterest(MultiblockPOI.DATA));
		assertArrayEquals(new int[]{3}, multiblock.getPointsOfInterest(MultiblockPOI.DATA_INPUT));
		assertArrayEquals(new int[0], multiblock.getPointsOfInterest(MultiblockPOI.DATA_OUTPUT));
	}

	@Test
	void testResolvedPOIsAreSortedAndDistinct()
	{
		TestMultiblock multiblock = new TestMultiblock();
		multiblock.definePOI(MultiblockPOI.DATA, 8, 2, 8);
		multiblock.definePOI(MultiblockPOI.DATA_INPUT, 5, 2);

		assertArrayEquals(new int[]{2, 5, 8}, multiblock.getPointsOfInterest(MultiblockPOI.DATA));
		assertArrayEquals(new int[]{2, 5, 8}, multiblock.getPointsOfInterest(MultiblockPOI.DATA_INPUT));
		assertArrayEquals(new int[]{2, 8}, multiblock.getPointsOfInterest(MultiblockPOI.DATA_OUTPUT));
	}

	@Test
	void testPOIHierarchyMatchesOnlyDirectBranches()
	{
		assertTrue(MultiblockPOI.DATA.matches(MultiblockPOI.DATA_INPUT));
		assertTrue(MultiblockPOI.DATA_INPUT.matches(MultiblockPOI.DATA));
		assertFalse(MultiblockPOI.DATA_INPUT.matches(MultiblockPOI.DATA_OUTPUT));

		assertTrue(MultiblockPOI.POWER.matches(MultiblockPOI.ENERGY_INPUT));
		assertFalse(MultiblockPOI.ENERGY_INPUT.matches(MultiblockPOI.ROTARY_INPUT));
	}

	private static class TestMultiblock extends MultiblockStuctureBase<TestTile>
	{
		private TestMultiblock()
		{
			super(new ResourceLocation("immersiveintelligence", "poi_test"));
		}

		private void definePOI(MultiblockPOI poi, int... positions)
		{
			addPOIPositions(poi, positions);
		}

		@Override
		protected BlockIIMultiblock<?> getBlock()
		{
			return null;
		}

		@Override
		protected int getMeta()
		{
			return 0;
		}

		@Override
		protected TestTile getMBInstance()
		{
			return new TestTile(this);
		}
	}

	private static class TestTile extends TileEntityMultiblockIIBase<TestTile>
	{
		private TestTile(MultiblockStuctureBase<TestTile> multiblock)
		{
			super(multiblock);
		}

		@Override
		protected void dummyCleanup()
		{

		}

		@Override
		protected void onUpdate()
		{

		}

		@Override
		public boolean isStackValid(int slot, ItemStack stack)
		{
			return false;
		}
	}
}
