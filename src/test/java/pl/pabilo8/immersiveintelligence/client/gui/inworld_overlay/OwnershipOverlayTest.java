package pl.pabilo8.immersiveintelligence.client.gui.inworld_overlay;

import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.chunk.IChunkProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import pl.pabilo8.immersiveintelligence.client.gui.inworld_overlay.OwnershipOverlay.Border;
import pl.pabilo8.immersiveintelligence.client.gui.inworld_overlay.OwnershipOverlay.Zone;
import pl.pabilo8.immersiveintelligence.common.util.IIColor;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.OwnerIdentity;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.property.chunk.chunk.ChunkClaimData;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.property.chunk.chunk.ChunkOwnership;
import pl.pabilo8.immersiveintelligence.test.GameTestWorld;

import java.util.ArrayList;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Checks the Battle Standard borders without an OpenGL context.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 30.12.2026
 */
class OwnershipOverlayTest extends GameTestWorld
{
	private final ArrayList<Border> borders = new ArrayList<>();
	private final BlockPos centre = new BlockPos(-29, 65, 20);
	private final IChunkProvider chunks = mock(IChunkProvider.class);
	private final UUID faction = UUID.randomUUID();
	private Chunk chunk;
	private Zone source;

	@BeforeEach
	void prepareTerrain()
	{
		ChunkPrimer primer = new ChunkPrimer();
		for(int x = 0; x < 16; x++)
			for(int z = 0; z < 16; z++)
				primer.setBlockState(x, 60+z, z, Blocks.STONE.getDefaultState());
		chunk = new Chunk(testManager.getWorld(0), primer, -2, 1);
		when(chunks.getLoadedChunk(-2, 1)).thenReturn(chunk);
		source = new Zone(centre, -2, 1, faction, IIColor.MC_RED);
	}

	@Test
	void mergesFlatRailsAndKeepsBothWhiteCornerPosts()
	{
		Zone capture = new Zone(new BlockPos(-24, 65, 24));
		capture.expand(5);
		capture.addSide(chunks, EnumFacing.NORTH, borders);
		assertEquals(1, borders.size());
		Border rail = borders.get(0);
		assertTrue(rail.startPost&&rail.endPost);
		assertEquals(8, rail.endX-rail.x);
	}

	@Test
	void captureSquareExpandsFromPropertyCentreAndHasNoWall()
	{
		Zone capture = new Zone(centre);
		assertFalse(capture.expand(0));
		assertFalse(capture.visible);
		assertFalse(capture.expand(5));
		assertEquals(-28.5-4, capture.minX);
		assertEquals(20.5+4, capture.maxZ);
		assertTrue(capture.expand(10));
		assertEquals(16, capture.maxX-capture.minX);
		assertEquals(16, capture.maxZ-capture.minZ);
		capture.addSide(chunks, EnumFacing.EAST, borders);
		assertEquals(13, borders.size());
		assertTrue(borders.stream().allMatch(border -> !border.wall&&border.colour.equals(IIColor.WHITE)));
	}

	@Test
	void factionBorderStaysCentredOnTheCaptureSquareAcrossChunkEdges()
	{
		Zone capture = new Zone(centre);
		Zone west = new Zone(centre, -3, 1, faction, IIColor.MC_RED);
		Zone north = new Zone(centre, -2, 0, faction, IIColor.MC_RED);
		assertFalse(source.expand(0));
		assertFalse(source.visible);
		assertEquals(-28.5, source.minX);
		assertEquals(20.5, source.minZ);

		assertFalse(source.expand(1.25f));
		capture.expand(1.25f);
		assertEquals(capture.minX+capture.maxX, source.minX+source.maxX);
		assertEquals(capture.minZ+capture.maxZ, source.minZ+source.maxZ);
		assertEquals(4, source.maxX-source.minX);
		assertEquals(4, source.maxZ-source.minZ);

		source.expand(5);
		west.expand(5);
		north.expand(5);
		capture.expand(5);
		assertTrue(west.visible&&north.visible);
		assertEquals(source.minX, west.maxX);
		assertEquals(source.minZ, north.maxZ);
		assertEquals(capture.minX+capture.maxX, west.minX+source.maxX);
		assertEquals(capture.minZ+capture.maxZ, north.minZ+source.maxZ);
		assertEquals(16, source.maxX-west.minX);
		assertEquals(16, source.maxZ-north.minZ);
	}

	@Test
	void factionBorderAdvancesOneChunkPerTenTicksAndStopsAtClaimEdges()
	{
		Zone east = new Zone(centre, -1, 1, faction, IIColor.MC_RED);
		Zone outer = new Zone(centre, 0, 3, faction, IIColor.MC_RED);
		assertFalse(east.expand(7.8125f));
		assertFalse(east.visible);
		assertTrue(source.expand(10));
		assertEquals(-32, source.minX);
		assertEquals(-16, source.maxX);
		assertFalse(east.expand(10));
		assertTrue(east.visible);
		assertEquals(source.maxX, east.minX);
		assertEquals(-12.5, east.maxX);
		assertFalse(east.expand(15.25f));
		assertEquals(-4.1, east.maxX, 0.00001);
		assertTrue(east.expand(20));
		assertEquals(0, east.maxX);
		assertFalse(outer.expand(17));
		assertFalse(outer.visible);
		assertFalse(outer.expand(20));
		assertTrue(outer.visible);
		assertEquals(3.5, outer.maxX);
		assertEquals(52.5, outer.maxZ);
		assertTrue(outer.expand(30));
		assertEquals(16, outer.maxX);
		assertEquals(64, outer.maxZ);
	}

	@Test
	void skipsUnknownAndInternalEdgesButShowsTheAdvancingFront()
	{
		Zone east = new Zone(centre, -1, 1, faction, IIColor.MC_BLUE);
		source.connect(EnumFacing.EAST, east);
		source.expand(5);
		east.expand(5);
		source.addSide(chunks, EnumFacing.EAST, borders);
		assertFalse(borders.isEmpty());
		borders.clear();
		source.expand(20);
		east.expand(20);
		source.addSide(chunks, EnumFacing.EAST, borders);
		source.addSide(chunks, EnumFacing.WEST, borders);
		assertTrue(borders.isEmpty());
	}

	@Test
	void differentFactionsRetainSeparateWallsAlongTheSharedBorder()
	{
		Zone east = new Zone(centre.east(16), -1, 1, UUID.randomUUID(), IIColor.MC_BLUE);
		source.connect(EnumFacing.EAST, east);
		source.expand(20);
		east.expand(20);
		source.addSide(chunks, EnumFacing.EAST, borders);
		assertEquals(16, borders.size());
		for(int z = 0; z < 16; z++)
		{
			Border border = borders.get(z);
			assertEquals(-16-3/32d, border.x);
			assertEquals(61.125+z, border.y);
			assertEquals(16+z, border.z);
			assertEquals(17+z, border.endZ);
			assertTrue(border.wall);
			assertEquals(IIColor.MC_RED, border.colour);
		}
	}

	@Test
	void usesTheRecordedClaimOriginAndFactionColour()
	{
		ChunkOwnership ownership = new ChunkOwnership(chunk);
		assertNull(Zone.claim(-2, 1, ownership));
		OwnerIdentity owner = new OwnerIdentity(new EntitySheep(testManager.getWorld(0))).withColor(IIColor.MC_BLUE);
		ownership.setOwner(owner);
		ownership.setClaimData(new ChunkClaimData(centre, 0));
		Zone zone = Zone.claim(-2, 1, ownership);
		assertNotNull(zone);
		assertEquals(centre, zone.centre);
		assertEquals(owner.getUUID(), zone.owner);
		assertEquals(owner.getColor(), zone.colour);
	}

	@Test
	void wallStartsOnTopOfThreePixelRailAndIsOneBlockTall()
	{
		source.connect(EnumFacing.SOUTH, null);
		source.expand(20);
		source.addSide(chunks, EnumFacing.SOUTH, borders);
		assertEquals(1, borders.size());
		Border border = borders.get(0);
		BufferBuilder buffer = new BufferBuilder(256);
		buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
		border.drawWall(buffer);
		buffer.finishDrawing();
		assertEquals(4, buffer.getVertexCount());
		int stride = buffer.getVertexFormat().getNextOffset();
		float base = buffer.getByteBuffer().getFloat(4);
		assertEquals(border.y+3/16d, base);
		assertEquals(base+1, buffer.getByteBuffer().getFloat(2*stride+4));
		int alpha = buffer.getByteBuffer().get(buffer.getVertexFormat().getColorOffset()+3)&255;
		assertTrue(alpha >= 204&&alpha <= 242);
	}
}
