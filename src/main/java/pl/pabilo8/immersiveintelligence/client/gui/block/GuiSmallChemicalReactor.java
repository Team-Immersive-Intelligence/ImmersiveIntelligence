package pl.pabilo8.immersiveintelligence.client.gui.block;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.fml.common.Optional.Method;
import pl.pabilo8.immersiveintelligence.client.gui.deco.DecoTileGui;
import pl.pabilo8.immersiveintelligence.client.gui.deco.component.storage.DecoBar;
import pl.pabilo8.immersiveintelligence.client.gui.deco.component.storage.DecoFluidTank;
import pl.pabilo8.immersiveintelligence.client.gui.deco.component.visual.DecoImage;
import pl.pabilo8.immersiveintelligence.client.gui.deco.component.visual.DecoImage.ImageAnimationDirection;
import pl.pabilo8.immersiveintelligence.client.gui.deco.util.*;
import pl.pabilo8.immersiveintelligence.common.IIGUI;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock0.tileentity.TileEntitySmallChemicalReactor;
import pl.pabilo8.immersiveintelligence.common.compat.jei.JEIHelper;
import pl.pabilo8.immersiveintelligence.common.gui.ContainerSmallChemicalReactor;
import pl.pabilo8.immersiveintelligence.common.util.IIColor;
import pl.pabilo8.immersiveintelligence.common.util.IIReference;
import pl.pabilo8.immersiveintelligence.common.util.ResLoc;

/**
 * @author Avalon (avalon@iiteam.net)
 * @updated 15.12.2026
 * @since 17.11.2026
 */

@DecoTemplate(name = "small_chemical_reactor", category = DecoGuiCategory.PRODUCTION_TILE)
public class GuiSmallChemicalReactor extends DecoTileGui<TileEntitySmallChemicalReactor, ContainerSmallChemicalReactor>
{
	@DecoResource
	public static final ResLoc TEXTURE = IIReference.RES_II.with("gui/small_chemical_reactor");
	private DecoImage imageProgress;

	public GuiSmallChemicalReactor(EntityPlayer player, TileEntitySmallChemicalReactor tile)
	{
		super(player, tile, IIGUI.SMALL_CHEMICAL_REACTOR);
	}

	@Override
	public void onInit()
	{
		startBackground()
				.withBox(DecoTextures.BG_STEEL, 0, 0, 216, 80)
				.withTitleBar(tile)
				.withInventorySlots(SlotStyle.IE_INPUT, container.bucketInputSlots)
				.withInventorySlots(SlotStyle.IE_CUSTOM3, container.itemInputSlot)
				.withInventorySlots(SlotStyle.IE_CUSTOM8, container.catalystSlot)
				.withInventorySlots(SlotStyle.IE_OUTPUT, container.slotsOutput)
				.withNextLayer()
				.withBox(DecoTextures.BG_WOODEN, DecoTextures.TEMPLATE_ROUND_WOODEN, 20, 80, 176, 88+8)
				.withInventorySlots(SlotStyle.VANILLA, container.playerInventory)
				.withInventoryTitleBar()
				.build();

		addComponents(
				new DecoBar(208, 0)
						.withTemplate(DecoTemplates.BAR_ELECTRIC_ENERGY.apply(tile.energyStorage)),
				imageProgress = new DecoImage(27, 29)
						.withSize(118, 37)
						.withImageLocation(TEXTURE, true)
						.withUV(128, 0, 0, 118, 37),
				new DecoImage(27, 29)
						.withSize(118, 37)
						.withImageLocation(TEXTURE, true)
						.withUV(128, 0, 37, 118, 74)
						.withAnimation(ImageAnimationDirection.LEFT_TO_RIGHT, DecoGuiUtils.getMultiblockProductionSingleProgress(tile))
						.withDisabled(true),
				new DecoFluidTank(26, 12)
						.withSize(48, 20)
						.withColorMarker(IIColor.fromPackedRGB(0x3e93ba))
						.withFluidTank(tile.tankInput1),
				new DecoFluidTank(26, 54)
						.withSize(48, 20)
						.withColorMarker(IIColor.fromPackedRGB(0xae3a3a))
						.withFluidTank(tile.tankInput2),
				new DecoFluidTank(146, 12)
						.withSize(24, 36)
						.withColorMarker(IIColor.fromPackedRGB(0xb55400))
						.withFluidTank(tile.tankOutput1)
		);
	}


	@Override
	@Method(modid = "jei")
	public void onInitJEICompat()
	{
		JEIHelper.addRecipesDecoGuiLink(this.imageProgress, "ii.small_chemical_reactor");
	}
}
