package pl.pabilo8.immersiveintelligence.client.render.multiblock.metal;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.Tessellator;
import net.minecraftforge.client.model.obj.OBJModel;
import pl.pabilo8.immersiveintelligence.client.util.amt.AMTUtils;
import pl.pabilo8.immersiveintelligence.client.util.amt.animation.IIAnimationCompiledMap;
import pl.pabilo8.immersiveintelligence.client.util.amt.models.AMTModel;
import pl.pabilo8.immersiveintelligence.client.util.amt.renderer.IIMultiblockRenderer;
import pl.pabilo8.immersiveintelligence.client.util.amt.renderer.IITileRenderer.RegisteredTileRenderer;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.tileentity.TileEntityCokeBattery;
import pl.pabilo8.immersiveintelligence.common.util.IIReference;

/**
 * @author Avalon (avalon@iiteam.net)
 * @since 13.11.2026
 */

@RegisteredTileRenderer(name = "multiblock/coke_battery", clazz = TileEntityCokeBattery.class)
public class CokeBatteryRenderer extends IIMultiblockRenderer<TileEntityCokeBattery>
{
	private static final int OVEN_COUNT = 6;
	private AMTModel model;
	private final IIAnimationCompiledMap[] ovenOn = new IIAnimationCompiledMap[OVEN_COUNT];
	private final IIAnimationCompiledMap[] ovenOutput = new IIAnimationCompiledMap[OVEN_COUNT];

	@Override
	public void drawAnimated(TileEntityCokeBattery te, BufferBuilder buf, float partialTicks, Tessellator tes)
	{
		model.defaultize();
		for(int i = 0; i < OVEN_COUNT; i++)
		{
			if(te.isOvenActive(i))
				ovenOn[i].apply(1f);

			float outputProgress = te.getOvenOutputProgress(i, partialTicks);
			if(outputProgress >= 0)
				ovenOutput[i].apply(outputProgress);
		}

		applyStandardMirroring(te, true);
		model.render(tes, buf);
		applyStandardMirroring(te, false);
	}

	@Override
	public void drawSimple(BufferBuilder buf, float partialTicks, Tessellator tes)
	{
		model.defaultize();
		model.render(tes, buf);
	}

	@Override
	public void compileModels(IBlockState state, OBJModel objModel)
	{
		model = new AMTModel(state, objModel);
		for(int i = 0; i < OVEN_COUNT; i++)
		{
			String oven = "oven"+(i+1);
			ovenOn[i] = IIAnimationCompiledMap.create(model, IIReference.RES_II.with("coke_battery/"+oven+"_on"));
			ovenOutput[i] = IIAnimationCompiledMap.create(model, IIReference.RES_II.with("coke_battery/"+oven+"_output"));
		}
	}

	@Override
	protected void nullifyModels()
	{
		super.nullifyModels();
		model = AMTUtils.disposeOf(model);
	}
}
