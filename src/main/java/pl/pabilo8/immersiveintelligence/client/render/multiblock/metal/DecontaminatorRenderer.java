package pl.pabilo8.immersiveintelligence.client.render.multiblock.metal;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.Tessellator;
import net.minecraftforge.client.model.obj.OBJModel;
import pl.pabilo8.immersiveintelligence.client.util.amt.AMTUtils;
import pl.pabilo8.immersiveintelligence.client.util.amt.animation.IIAnimationCachedMap;
import pl.pabilo8.immersiveintelligence.client.util.amt.models.AMTCachedModel;
import pl.pabilo8.immersiveintelligence.client.util.amt.models.AMTCachedModelBuilder;
import pl.pabilo8.immersiveintelligence.client.util.amt.renderer.IIMultiblockRenderer;
import pl.pabilo8.immersiveintelligence.client.util.amt.renderer.IITileRenderer.RegisteredTileRenderer;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.tileentity.decontaminator.DroneHangar.Bay;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.tileentity.decontaminator.TileEntityDecontaminator;
import pl.pabilo8.immersiveintelligence.common.util.IIReference;

/**
 * Animates each hangar from its server phase and completion time.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 16.12.2026
 */
@RegisteredTileRenderer(name = "multiblock/decontaminator", clazz = TileEntityDecontaminator.class)
public class DecontaminatorRenderer extends IIMultiblockRenderer<TileEntityDecontaminator>
{
	private AMTCachedModel<TileEntityDecontaminator> model;
	private final IIAnimationCachedMap[] begin = new IIAnimationCachedMap[4], end = new IIAnimationCachedMap[4], land = new IIAnimationCachedMap[4];

	//--- Hangar Animation ---//

	@Override
	public void drawAnimated(TileEntityDecontaminator tile, BufferBuilder buf, float partialTicks, Tessellator tes)
	{
		model.getVariant(tile).defaultize();
		long time = tile.getWorld().getTotalWorldTime();

		//Animate each drone bay
		for(int i = 0; i < begin.length; i++)
		{
			Bay bay = tile.hangar.bays[i];
			float progress = bay.progress(time, partialTicks);
			switch(bay.state)
			{
				case DEPLOY_BEGIN -> begin[i].apply(progress);
				case DEPLOY_END -> end[i].apply(progress);
				case LANDING -> land[i].apply(progress);
				case DOCKED -> begin[i].apply(0);
				default -> end[i].apply(1);
			}
		}
		applyStandardMirroring(tile, true);
		model.render(tes, buf);
		applyStandardMirroring(tile, false);
	}

	@Override
	public void drawSimple(BufferBuilder buf, float partialTicks, Tessellator tes)
	{
		//Display docked drones
		model.getVariant(null).defaultize();
		for(IIAnimationCachedMap animation : begin)
			animation.apply(0);
		model.render(tes, buf);
	}

	//--- Model Loading ---//

	@Override
	public void compileModels(IBlockState state, OBJModel obj)
	{
		model = AMTCachedModelBuilder.startTileEntityModel(TileEntityDecontaminator.class)
				.withModel(obj).withHeader(IIReference.RES_BLOCK_MODEL.with("multiblock/decontaminator/decontaminator.obj.amt")).build();
		for(int i = 0; i < begin.length; i++)
		{
			begin[i] = IIAnimationCachedMap.create(model, IIReference.RES_II.with("decontaminator/deploy_begin", i+1));
			end[i] = IIAnimationCachedMap.create(model, IIReference.RES_II.with("decontaminator/deploy_end", i+1));
			land[i] = IIAnimationCachedMap.create(model, IIReference.RES_II.with("decontaminator/land", i+1));
		}
	}

	@Override
	protected void nullifyModels()
	{
		super.nullifyModels();
		model = AMTUtils.disposeOf(model);
	}
}
