package pl.pabilo8.immersiveintelligence.client.gui.block;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.fluids.FluidStack;
import pl.pabilo8.immersiveintelligence.api.crafting.AtmosphericCondenserRecipe;
import pl.pabilo8.immersiveintelligence.api.crafting.recipe.IIMultiblockRecipe;
import pl.pabilo8.immersiveintelligence.client.gui.deco.DecoTileGui;
import pl.pabilo8.immersiveintelligence.client.gui.deco.component.label.DecoLabel;
import pl.pabilo8.immersiveintelligence.client.gui.deco.component.storage.DecoBar;
import pl.pabilo8.immersiveintelligence.client.gui.deco.component.storage.DecoFluidTank;
import pl.pabilo8.immersiveintelligence.client.gui.deco.component.visual.DecoImage;
import pl.pabilo8.immersiveintelligence.client.gui.deco.util.*;
import pl.pabilo8.immersiveintelligence.common.IIGUI;
import pl.pabilo8.immersiveintelligence.common.IIUtils;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock0.tileentity.TileEntityAtmosphericCondenser;
import pl.pabilo8.immersiveintelligence.common.compat.jei.JEIHelper;
import pl.pabilo8.immersiveintelligence.common.gui.ContainerAtmosphericCondenser;
import pl.pabilo8.immersiveintelligence.common.util.IIColor;
import pl.pabilo8.immersiveintelligence.common.util.ResLoc;

/**
 * @author Avalon (avalon@iiteam.net)
 * @author Pabilo8 (pabilo@iiteam.net)
 * @updated 16.12.2026
 * @ii-approved 0.3.2
 * @since 04.11.2026
 */
@DecoTemplate(name = "atmospheric_condenser", category = DecoGuiCategory.PRODUCTION_TILE)
public class GuiAtmosphericCondenser extends DecoTileGui<TileEntityAtmosphericCondenser, ContainerAtmosphericCondenser>
{
	private DecoImage[] dimensionImages = new DecoImage[7];

	public GuiAtmosphericCondenser(EntityPlayer player, TileEntityAtmosphericCondenser tile)
	{
		super(player, tile, IIGUI.ATMOSPHERIC_CONDENSER);
	}

	@Override
	public void onInit()
	{
		startBackground()
				.withBox(DecoTextures.BG_STEEL, 0, 0, 232, 110)
				.withTitleBar(tile)
				.withInventorySlots(SlotStyle.IE_INPUT, container.bucketInputSlots)
				.withInventorySlots(SlotStyle.IE_OUTPUT, container.bucketOutputSlots)
				.withNextLayer()
				.withBox(DecoTextures.BG_WOODEN, DecoTextures.TEMPLATE_ROUND_WOODEN, 28, 110, 176, 92)
				.withInventorySlots(SlotStyle.VANILLA, container.playerInventory)
				.withInventoryTitleBar()
				.withNextLayer()
				.withBox(DecoTextures.BG_STEEL, DecoTextures.TEMPLATE_SQUARE, 0, 0, 138, 110)
				.withNextLayer()
				.withBox(DecoTextures.BG_PAPER, DecoTextures.TEMPLATE_PAPER, 4, 4, 130, 88)
				.build();

		//Fluid tanks
		IIColor[] tankColors = new IIColor[]{IIColor.fromPackedRGB(0xae3a3a), IIColor.fromPackedRGB(0x366426), IIColor.fromPackedRGB(0x38728d)};
		for(int i = 0; i < container.bucketInputSlots.length; i++)
			addComponents(new DecoFluidTank(container.bucketInputSlots[i].xPos-4, 29+3+1+4-2)
					.withSize(24, 50)
					.withColorMarker(tankColors[i])
					.withFluidTank(tile.getOutputTank(i)));

		//Bottom energy storage bar
		addComponent(new DecoBar(9, 94+2)
				.withTemplate(DecoTemplates.BAR_ELECTRIC_ENERGY.apply(tile.energyStorage))
				.withHorizontalMode(true)
				.withSize(126, 10));

		String dimension = tile.getWorld().provider.getDimensionType().getName();
		AtmosphericCondenserRecipe recipe = IIMultiblockRecipe.getRecipe(AtmosphericCondenserRecipe.class, dimension);
		if(recipe==null)
			addLabel("ii.gui.atmospheric_condenser.no_recipe", 11, 30)
					.withWidth(122)
					.withAlign(DecoAlignment.TOP_LEFT)
					.withWrapping(true);
		else
		{
			//Dimension name label
			addLabel(new DecoLabel(fontRenderer, 11, 9))
					.withRawText(recipe.getTranslatedDimensionName())
					.withSize(122, 9)
					.withAlign(DecoAlignment.CENTER);

			//Dimension stylized "horizontal line" image
			ResLoc image = recipe.image;
			for(int i = 0; i < dimensionImages.length; i++)
				dimensionImages[i] = addComponent(new DecoImage(14+16*i, 18).
						withImageLocation(image, false)
						.withUV(16, 0, i%2*8, 16, (i%2*8)+8)
						.withSize(16, 8)
				);

			//List of extracted gasses
			DecoLabel gases = addLabel("ii.gui.atmospheric_condenser.collection", 8, 30)
					.withWidth(122+8)
					.withAlign(DecoAlignment.TOP_LEFT)
					.withWrapping(true);
			for(FluidStack output : recipe.fluidOutputs)
				gases.addRawText(" - "+IIUtils.getFluidNameOverlayText(output));
		}


	}

	@Override
	public void onInitJEICompat()
	{
		super.onInitJEICompat();
		for(DecoImage dimensionImage : dimensionImages)
			JEIHelper.addRecipesDecoGuiLink(dimensionImage, "ii.atmospheric_condenser");
	}
}
