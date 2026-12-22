package pl.pabilo8.immersiveintelligence.client.render.ammunition;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.tileentity.TileEntityItemStackRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Tuple;
import net.minecraftforge.client.model.obj.OBJModel;
import pl.pabilo8.immersiveintelligence.api.ammo.AmmoRegistry;
import pl.pabilo8.immersiveintelligence.client.model.builtin.IAmmoModel;
import pl.pabilo8.immersiveintelligence.client.render.ammunition.TripmineRenderer.TripmineItemStackRenderer;
import pl.pabilo8.immersiveintelligence.client.util.amt.renderer.IITileRenderer;
import pl.pabilo8.immersiveintelligence.client.util.amt.renderer.IITileRenderer.RegisteredTileRenderer;
import pl.pabilo8.immersiveintelligence.common.IIContent;
import pl.pabilo8.immersiveintelligence.common.block.mines.BlockIIMine.ItemBlockMineBase;
import pl.pabilo8.immersiveintelligence.common.block.mines.tileentity.TileEntityTripMine;
import pl.pabilo8.immersiveintelligence.common.entity.ammo.types.EntityAmmoMine;

/**
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 02.02.2021
 */
@RegisteredTileRenderer(name = "tripmine", clazz = TileEntityTripMine.class, teisrClazz = TripmineItemStackRenderer.class)
public class TripmineRenderer extends IITileRenderer<TileEntityTripMine>
{
	private IAmmoModel<ItemBlockMineBase, EntityAmmoMine> model;

	@Override
	public void draw(TileEntityTripMine te, BufferBuilder buf, float partialTicks, Tessellator tes)
	{
		MineCoverRenderer.render(te, buf, tes);
		GlStateManager.translate(0.5, 0, 0.5);

		GlStateManager.translate(0, 0.03125f*(16-te.digLevel)-0.5, 0);
		model.renderAmmoComplete(false, te.getMineStack());
	}

	@Override
	protected Tuple<IBlockState, IBakedModel> getModelFromBlockState(TileEntityTripMine te)
	{
		return ACCEPTABLE;
	}

	@Override
	public void compileModels(IBlockState state, OBJModel model)
	{
		this.model = AmmoRegistry.getModel((ItemBlockMineBase)IIContent.blockTripmine.itemBlock);
	}

	@Override
	protected void nullifyModels()
	{

	}

	public static class TripmineItemStackRenderer extends TileEntityItemStackRenderer
	{
		@Override
		public void renderByItem(ItemStack stack, float partialTicks)
		{
			GlStateManager.pushMatrix();
			GlStateManager.translate(0, 0.35, 0);
			GlStateManager.scale(1.75, 1.75, 1.75);

			ItemBlockMineBase ammo = (ItemBlockMineBase)IIContent.blockTripmine.itemBlock;
			assert ammo!=null;
			if(ammo.isBulletCore(stack))
				AmmoRegistry.getModel(ammo).renderCore(stack);
			else
				AmmoRegistry.getModel(ammo).renderAmmoComplete(false, stack);

			GlStateManager.popMatrix();
		}
	}
}
