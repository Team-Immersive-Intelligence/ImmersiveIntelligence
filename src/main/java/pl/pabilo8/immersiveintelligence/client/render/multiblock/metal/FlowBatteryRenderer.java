package pl.pabilo8.immersiveintelligence.client.render.multiblock.metal;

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
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock0.tileentity.TileEntityFlowBattery;
import pl.pabilo8.immersiveintelligence.common.util.IIReference;
import pl.pabilo8.immersiveintelligence.common.util.ResLoc;

/**
 * Renders the two electrolyte drawers of the Flow Battery.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 23.12.2026
 */
@SideOnly(Side.CLIENT)
@RegisteredTileRenderer(name = "multiblock/flow_battery", clazz = TileEntityFlowBattery.class)
public class FlowBatteryRenderer extends IIMultiblockRenderer<TileEntityFlowBattery>
{
	private AMTModel model;
	private IIAnimationCompiledMap drawer1, drawer2;

	@Override
	public void drawAnimated(TileEntityFlowBattery tile, BufferBuilder buffer, float partialTicks, Tessellator tessellator)
	{
		drawer1.apply(tile.drawer1.getProgress(partialTicks));
		drawer2.apply(tile.drawer2.getProgress(partialTicks));
		applyStandardMirroring(tile, true);
		model.render(tessellator, buffer);
		applyStandardMirroring(tile, false);
	}

	@Override
	public void drawSimple(BufferBuilder buffer, float partialTicks, Tessellator tessellator)
	{
		drawer1.apply(0);
		drawer2.apply(0);
		model.render(tessellator, buffer);
	}

	@Override
	public void compileModels(IBlockState state, OBJModel objModel)
	{
		model = new AMTModel(state, objModel);
		drawer1 = IIAnimationCompiledMap.create(model, ResLoc.of(IIReference.RES_II, "flow_battery/drawer1"));
		drawer2 = IIAnimationCompiledMap.create(model, ResLoc.of(IIReference.RES_II, "flow_battery/drawer2"));
	}

	@Override
	protected void nullifyModels()
	{
		super.nullifyModels();
		model = AMTUtils.disposeOf(model);
		drawer1 = drawer2 = null;
	}
}
