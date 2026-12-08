package pl.pabilo8.immersiveintelligence.client.render.multiblock.wooden;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.Tessellator;
import net.minecraftforge.client.model.obj.OBJModel;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import pl.pabilo8.immersiveintelligence.client.util.amt.AMTUtils;
import pl.pabilo8.immersiveintelligence.client.util.amt.animation.IIAnimationCompiledMap;
import pl.pabilo8.immersiveintelligence.client.util.amt.models.AMTModel;
import pl.pabilo8.immersiveintelligence.client.util.amt.renderer.IIMultiblockRenderer;
import pl.pabilo8.immersiveintelligence.client.util.amt.renderer.IITileRenderer.RegisteredTileRenderer;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.wooden_multiblock.multiblock.MultiblockSteamEngine;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.wooden_multiblock.tileentity.TileEntitySteamEngine;

/**
 * Renders the moving parts of the Steam Engine.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 07.12.2026
 */
@SideOnly(Side.CLIENT)
@RegisteredTileRenderer(name = "multiblock/steam_engine", clazz = TileEntitySteamEngine.class)
public class SteamEngineRenderer extends IIMultiblockRenderer<TileEntitySteamEngine>
{
	private AMTModel model;
	private IIAnimationCompiledMap workAnimation;

	@Override
	public void drawAnimated(TileEntitySteamEngine tile, BufferBuilder buffer, float partialTicks, Tessellator tessellator)
	{
		workAnimation.apply(tile.getAnimationProgress(partialTicks));
		applyStandardMirroring(tile, true);
		model.render(tessellator, buffer);
		applyStandardMirroring(tile, false);
	}

	@Override
	public void drawSimple(BufferBuilder buffer, float partialTicks, Tessellator tessellator)
	{
		workAnimation.apply(0);
		model.render(tessellator, buffer);
	}

	@Override
	public void compileModels(IBlockState state, OBJModel objModel)
	{
		model = new AMTModel(state, objModel);
		workAnimation = IIAnimationCompiledMap.create(model, MultiblockSteamEngine.WORK_ANIMATION);
	}

	@Override
	protected void nullifyModels()
	{
		super.nullifyModels();
		model = AMTUtils.disposeOf(model);
		workAnimation = null;
	}
}
