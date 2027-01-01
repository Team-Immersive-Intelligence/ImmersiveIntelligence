package pl.pabilo8.immersiveintelligence.client.gui.inworld_overlay;

import blusunrize.immersiveengineering.client.ClientUtils;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;
import org.lwjgl.opengl.GL11;
import pl.pabilo8.immersiveintelligence.client.ClientEventHandler;
import pl.pabilo8.immersiveintelligence.client.IIClientUtils;
import pl.pabilo8.immersiveintelligence.client.util.amt.AMTUtils;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Factions;
import pl.pabilo8.immersiveintelligence.common.util.IIColor;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.DiplomacyHandler;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.OwnerIdentity;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.property.IOwnableProperty;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.property.chunk.chunk.IChunkOwnership;
import pl.pabilo8.immersiveintelligence.common.util.item.IIItemUtils;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Shows capture ranges and faction borders while the player holds a Battle Standard.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @updated 30.12.2026
 * @since 29.05.2023
 */
public class OwnershipOverlay extends InWorldOverlayBase
{
	private final List<Zone> zones = new ArrayList<>();
	private final List<Border> borders = new ArrayList<>();
	private BlockPos origin;
	private int displayList, distance, claimRadius;
	private long openedAt, cachedAt;
	private boolean compiled;

	@Override
	public void draw(@Nonnull EntityPlayer player, @Nonnull World world, @Nullable RayTraceResult mouseOver, float partialTicks)
	{
		if(!ClientEventHandler.showFactionOverlay||!Factions.enableFactions||
				!IIItemUtils.isItemInAnyHand(player, IIItemUtils::isBattleStandard))
		{
			if(origin!=null)
				clear();
			return;
		}

		Minecraft mc = Minecraft.getMinecraft();
		Entity camera = mc.getRenderViewEntity();
		if(camera==null)
			camera = player;
		long now = world.getTotalWorldTime();
		if(origin==null||now < cachedAt)
			openedAt = now;
		int radius = DiplomacyHandler.getInstance(true).getClientClaimRadius();
		if(origin==null||now < cachedAt||now-cachedAt > 80||claimRadius!=radius||distance!=mc.gameSettings.renderDistanceChunks
				||camera.chunkCoordX!=(origin.getX()>>4)||camera.chunkCoordZ!=(origin.getZ()>>4))
		{
			origin = camera.getPosition();
			distance = mc.gameSettings.renderDistanceChunks;
			claimRadius = radius;
			cachedAt = now;
			refresh(world);
		}
		if(zones.isEmpty())
			return;

		double x = camera.lastTickPosX+(camera.posX-camera.lastTickPosX)*partialTicks;
		double y = camera.lastTickPosY+(camera.posY-camera.lastTickPosY)*partialTicks;
		double z = camera.lastTickPosZ+(camera.posZ-camera.lastTickPosZ)*partialTicks;
		float scroll = AMTUtils.getDebugProgress(80, partialTicks);
		GlStateManager.pushMatrix();
		GlStateManager.translate(origin.getX()-x, -y, origin.getZ()-z);
		ClientUtils.bindTexture("minecraft:textures/misc/forcefield.png");
		//Scroll the texture independently of the cached wall vertices.
		GlStateManager.matrixMode(GL11.GL_TEXTURE);
		GlStateManager.pushMatrix();
		GlStateManager.translate(-scroll, -scroll, 0);
		GlStateManager.matrixMode(GL11.GL_MODELVIEW);
		GL11.glPushAttrib(GL11.GL_ENABLE_BIT|GL11.GL_COLOR_BUFFER_BIT|GL11.GL_DEPTH_BUFFER_BIT|GL11.GL_CURRENT_BIT);
		try
		{
			GL11.glEnable(GL11.GL_BLEND);
			GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
			GL11.glDepthMask(false);
			GL11.glDisable(GL11.GL_CULL_FACE);
			GL11.glDisable(GL11.GL_ALPHA_TEST);
			GL11.glDisable(GL11.GL_LIGHTING);
			if(compiled)
				GlStateManager.callList(displayList);
			else
				drawExpansion(world, now-openedAt+partialTicks);
		} finally
		{
			GL11.glPopAttrib();
			GlStateManager.matrixMode(GL11.GL_TEXTURE);
			GlStateManager.popMatrix();
			GlStateManager.matrixMode(GL11.GL_MODELVIEW);
			IIClientUtils.bindAtlas();
			GlStateManager.popMatrix();
		}
	}

	public void clear()
	{
		if(displayList!=0)
			GLAllocation.deleteDisplayLists(displayList);
		displayList = 0;
		compiled = false;
		origin = null;
		zones.clear();
		borders.clear();
	}

	private void refresh(World world)
	{
		compiled = false;
		zones.clear();
		DiplomacyHandler diplomacy = DiplomacyHandler.getInstance(true);
		int left = (origin.getX()>>4)-distance, front = (origin.getZ()>>4)-distance;
		int size = distance*2+1;
		Zone[][] claims = new Zone[size][size];
		boolean[][] loaded = new boolean[size][size];
		for(int x = 0; x < size; x++)
			for(int z = 0; z < size; z++)
			{
				Chunk chunk = world.getChunkProvider().getLoadedChunk(left+x, front+z);
				if(chunk==null)
					continue;
				loaded[x][z] = true;
				for(TileEntity tile : chunk.getTileEntityMap().values())
				{
					if(!(tile instanceof IOwnableProperty)||tile.isInvalid())
						continue;
					IOwnableProperty property = (IOwnableProperty)tile;
					if(property.master()==property&&property.isValid()&&property.canBeCaptured())
						zones.add(new Zone(property.getIIPos()));
				}
				Zone claim = Zone.claim(chunk.x, chunk.z, diplomacy.getChunkOwnership(chunk));
				if(claim!=null)
				{
					claims[x][z] = claim;
					zones.add(claim);
				}
			}

		for(int x = 0; x < size; x++)
			for(int z = 0; z < size; z++)
				if(claims[x][z]!=null)
					for(EnumFacing side : EnumFacing.HORIZONTALS)
					{
						int ix = x+side.getFrontOffsetX(), iz = z+side.getFrontOffsetZ();
						if(ix >= 0&&iz >= 0&&ix < size&&iz < size&&loaded[ix][iz])
							claims[x][z].connect(side, claims[ix][iz]);
					}
	}

	private void drawExpansion(World world, float ticks)
	{
		boolean settled = true;
		for(Zone zone : zones)
			settled &= zone.expand(ticks);
		borders.clear();
		for(Zone zone : zones)
			if(zone.visible)
				for(EnumFacing side : EnumFacing.HORIZONTALS)
					zone.addSide(world.getChunkProvider(), side, borders);

		if(settled)
		{
			if(displayList==0)
				displayList = GLAllocation.generateDisplayLists(1);
			GlStateManager.glNewList(displayList, GL11.GL_COMPILE_AND_EXECUTE);
		}
		Tessellator tes = Tessellator.getInstance();
		BufferBuilder buffer = tes.getBuffer();
		buffer.setTranslation(-origin.getX(), 0, -origin.getZ());
		try
		{
			GL11.glDisable(GL11.GL_TEXTURE_2D);
			buffer.begin(GL11.GL_TRIANGLE_STRIP, DefaultVertexFormats.POSITION_COLOR);
			for(Border border : borders)
				border.drawRail(buffer);
			tes.draw();
			GL11.glEnable(GL11.GL_TEXTURE_2D);
			buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
			for(Border border : borders)
				if(border.wall)
					border.drawWall(buffer);
			tes.draw();
		} finally
		{
			buffer.setTranslation(0, 0, 0);
			if(settled)
				GlStateManager.glEndList();
		}
		compiled = settled;
	}

	/**
	 * A capture square or the part of a faction's expanding claim inside one chunk.
	 */
	static class Zone
	{
		final BlockPos centre;
		final UUID owner;
		final IIColor colour;
		final int left, front;
		final Zone[] neighbours = new Zone[4];
		int knownSides;
		double minX, maxX, minZ, maxZ;
		boolean visible;

		Zone(BlockPos centre)
		{
			this(centre, 0, 0, null, IIColor.WHITE);
		}

		Zone(BlockPos centre, int chunkX, int chunkZ, @Nullable UUID owner, IIColor colour)
		{
			this.centre = centre;
			this.owner = owner;
			this.colour = colour;
			left = chunkX<<4;
			front = chunkZ<<4;
		}

		@Nullable
		static Zone claim(int x, int z, @Nullable IChunkOwnership ownership)
		{
			if(ownership==null||ownership.getClaimData()==null)
				return null;
			OwnerIdentity faction = ownership.getOwner();
			if(faction==null||faction.isInvalid()||DiplomacyHandler.NEUTRAL_UUID.equals(faction.getUUID()))
				return null;
			return new Zone(ownership.getClaimData().getClaimBlockPos(), x, z, faction.getUUID(), faction.getColor());
		}

		void connect(EnumFacing side, @Nullable Zone neighbour)
		{
			knownSides |= 1<<side.getHorizontalIndex();
			neighbours[side.getHorizontalIndex()] = neighbour;
		}

		boolean expand(float ticks)
		{
			double x = centre.getX()+0.5, z = centre.getZ()+0.5;
			double progress = ticks/10d;
			if(owner==null)
			{
				double first = Math.min(1, progress);
				double radius = DiplomacyHandler.getInstance(true).getClientClaimRadius()*first;
				visible = radius > 0;
				minX = x-radius;
				maxX = x+radius;
				minZ = z-radius;
				maxZ = z+radius;
				return first==1;
			}

			//Clip the same property-centred square to each claimed chunk.
			double radius = 16*progress;
			minX = Math.max(left, x-radius);
			maxX = Math.min(left+16, x+radius);
			minZ = Math.max(front, z-radius);
			maxZ = Math.min(front+16, z+radius);
			visible = maxX > minX&&maxZ > minZ;
			return minX==left&&maxX==left+16&&minZ==front&&maxZ==front+16;
		}

		double edge(EnumFacing side)
		{
			switch(side)
			{
				case WEST:
					return minX;
				case EAST:
					return maxX;
				case NORTH:
					return minZ;
				default:
					return maxZ;
			}
		}

		void addSide(IChunkProvider chunks, EnumFacing side, List<Border> output)
		{
			boolean alongX = side.getFrontOffsetX()==0;
			double from = alongX?minX: minZ, to = alongX?maxX: maxZ;
			double line = edge(side);
			int index = side.getHorizontalIndex();
			if(owner!=null)
			{
				int boundary = (alongX?front: left)+(side.getAxisDirection()==EnumFacing.AxisDirection.POSITIVE?16: 0);
				if(line==boundary&&(knownSides&(1<<index))==0)
					return;
				Zone neighbour = neighbours[index];
				if(neighbour!=null&&neighbour.visible&&line==neighbour.edge(side.getOpposite()))
				{
					if(owner.equals(neighbour.owner))
					{
						//Only hide the overlap while the two fronts meet.
						addRun(chunks, side, line, from, Math.min(to, alongX?neighbour.minX: neighbour.minZ), output);
						from = Math.max(from, alongX?neighbour.maxX: neighbour.maxZ);
					}
					else
						line -= (side.getFrontOffsetX()+side.getFrontOffsetZ())*3/32d;
				}
			}
			addRun(chunks, side, line, from, to, output);
		}

		private void addRun(IChunkProvider chunks, EnumFacing side, double line, double from, double to, List<Border> output)
		{
			if(to <= from)
				return;
			boolean alongX = side.getFrontOffsetX()==0;
			//Sample the block inside this claim on the south and east edges.
			double inside = side.getAxisDirection()==EnumFacing.AxisDirection.POSITIVE?Math.nextDown(line): line;
			Border run = null;
			for(double start = from; start < to; )
			{
				double end = Math.min(to, Math.floor(start)+1);
				int x = MathHelper.floor(alongX?start: inside), z = MathHelper.floor(alongX?inside: start);
				Chunk chunk = chunks.getLoadedChunk(x>>4, z>>4);
				BlockPos top = chunk==null?null: chunk.getPrecipitationHeight(new BlockPos(x, 0, z)).down();
				if(top==null||top.getY() < 0)
					run = null;
				else
				{
					IBlockState state = chunk.getBlockState(top);
					double y = top.getY()+(state.isFullCube()?1: state.getBoundingBox(chunk.getWorld(), top).maxY)+0.125;
					if(run!=null&&run.y==y)
					{
						if(alongX)
							run.endX = end;
						else
							run.endZ = end;
					}
					else
					{
						run = new Border(alongX, line, start, end, y, run==null?Double.NaN: run.y, colour, owner!=null);
						run.startPost = owner==null&&alongX&&start==from;
						output.add(run);
					}
					run.endPost = owner==null&&alongX&&end==to;
				}
				start = end;
			}
		}
	}

	/**
	 * A terrain step with a solid rail and an optional faction wall.
	 */
	static class Border
	{
		final double x, z, y, previous;
		double endX, endZ;
		boolean startPost, endPost;
		final IIColor colour;
		final boolean wall;

		Border(boolean alongX, double line, double from, double to, double y, double previous, IIColor colour, boolean wall)
		{
			x = alongX?from: line;
			z = alongX?line: from;
			endX = alongX?to: line;
			endZ = alongX?line: to;
			this.y = y;
			this.previous = previous;
			this.colour = colour;
			this.wall = wall;
		}

		void drawRail(BufferBuilder buffer)
		{
			float r = colour.red/255f, g = colour.green/255f, b = colour.blue/255f;
			double dx = x==endX?3/32d: 0, dz = z==endZ?3/32d: 0;
			RenderGlobal.addChainedFilledBoxVertices(buffer, x-dx, y, z-dz, endX+dx, y+3/16d, endZ+dz, r, g, b, 0.9f);
			if(!Double.isNaN(previous)&&previous!=y)
				RenderGlobal.addChainedFilledBoxVertices(buffer, x-3/32d, Math.min(previous, y), z-3/32d,
						x+3/32d, Math.max(previous, y)+3/16d, z+3/32d, r, g, b, 0.9f);
			if(startPost)
				RenderGlobal.addChainedFilledBoxVertices(buffer, x-3/32d, y, z-3/32d, x+3/32d, y+0.625, z+3/32d, r, g, b, 0.9f);
			if(endPost)
				RenderGlobal.addChainedFilledBoxVertices(buffer, endX-3/32d, y, endZ-3/32d, endX+3/32d, y+0.625, endZ+3/32d, r, g, b, 0.9f);
		}

		void drawWall(BufferBuilder buffer)
		{
			double bottom = y+3/16d, top = bottom+1;
			double start = x==endX?z: x;
			double u = start-Math.floor(start), endU = u+(endX-x)+(endZ-z);
			int alpha = 230;
			buffer.pos(x, bottom, z).tex(u, 1).color(colour.red, colour.green, colour.blue, alpha).endVertex();
			buffer.pos(endX, bottom, endZ).tex(endU, 1).color(colour.red, colour.green, colour.blue, alpha).endVertex();
			buffer.pos(endX, top, endZ).tex(endU, 0).color(colour.red, colour.green, colour.blue, alpha).endVertex();
			buffer.pos(x, top, z).tex(u, 0).color(colour.red, colour.green, colour.blue, alpha).endVertex();
		}
	}
}
