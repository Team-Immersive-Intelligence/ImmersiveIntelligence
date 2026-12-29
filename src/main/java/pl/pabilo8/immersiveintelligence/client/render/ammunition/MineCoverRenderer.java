package pl.pabilo8.immersiveintelligence.client.render.ammunition;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.BlockRendererDispatcher;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.math.BlockPos;
import org.lwjgl.opengl.GL11;
import pl.pabilo8.immersiveintelligence.client.util.amt.AMTUtils;
import pl.pabilo8.immersiveintelligence.common.block.mines.tileentity.TileEntityMineBase;

/**
 * Renders the cover with the block model and biome colours at the mine position.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 21.12.2026
 */
final class MineCoverRenderer
{
	private MineCoverRenderer()
	{
	}

	static void render(TileEntityMineBase mine, BufferBuilder buffer, Tessellator tessellator)
	{
		IBlockState cover = mine.getCover();
		if(cover==null)
			return;

		BlockPos pos = mine.getPos();
		BlockRendererDispatcher renderer = AMTUtils.getBRD();
		GlStateManager.disableLighting();
		buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.BLOCK);
		buffer.setTranslation(-pos.getX(), -pos.getY(), -pos.getZ());
		renderer.getBlockModelRenderer().renderModel(mine.getWorld(), renderer.getModelForState(cover), cover, pos, buffer, false);
		buffer.setTranslation(0, 0, 0);
		tessellator.draw();
		GlStateManager.enableLighting();
	}
}
