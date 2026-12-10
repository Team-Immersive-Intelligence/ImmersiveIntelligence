package pl.pabilo8.immersiveintelligence.client.gui.block;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.Optional.Method;
import pl.pabilo8.immersiveintelligence.client.gui.deco.DecoTileGui;
import pl.pabilo8.immersiveintelligence.client.gui.deco.component.storage.DecoBarGroup;
import pl.pabilo8.immersiveintelligence.client.gui.deco.component.visual.DecoImage;
import pl.pabilo8.immersiveintelligence.client.gui.deco.component.visual.DecoImage.ImageAnimationDirection;
import pl.pabilo8.immersiveintelligence.client.gui.deco.util.*;
import pl.pabilo8.immersiveintelligence.common.IIGUI;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.wooden_multiblock.tileentity.TileEntitySawmill;
import pl.pabilo8.immersiveintelligence.common.compat.jei.JEIHelper;
import pl.pabilo8.immersiveintelligence.common.gui.ContainerSawmill;
import pl.pabilo8.immersiveintelligence.common.util.IIReference;
import pl.pabilo8.immersiveintelligence.common.util.ResLoc;

/**
 * @author Pabilo8 (pabilo@iiteam.net)
 * @updated 01.07.2025
 * @ii-approved 0.3.1
 * @since 10.07.2019
 */
@DecoTemplate(name = "wooden_gearbox", category = DecoGuiCategory.PRODUCTION_TILE)
public class GuiSawmill extends DecoTileGui<TileEntitySawmill, ContainerSawmill>
{
	@DecoResource
	public static final ResourceLocation PROGRESS_ARROW = ResLoc.of(IIReference.RES_II, "gui/sawmill");
	private DecoImage imageProgress;

	public GuiSawmill(EntityPlayer player, TileEntitySawmill tile)
	{
		super(player, tile, IIGUI.SAWMILL);
	}

	//--- Setup ---//

	@Override
	public void onInit()
	{
		syncAnimatedParts(tile.vise, true);
		startBackground()
				.withBox(DecoTextures.BG_WOODEN, DecoTextures.TEMPLATE_ROUND_WOODEN, 8, 0, 176-24, 76)
				.withStandaloneFrame(6+8, 12, 128+4-2, 64-8, DecoTextures.FRAME_CORNERS_BRASS, 4, true)
				.withTitleBar(tile)
				.withBox(DecoTextures.BG_WOODEN, DecoTextures.TEMPLATE_ROUND_WOODEN, 0, 76, 176, 92)
				.withInventorySlots(SlotStyle.IE_INPUT, container.slotInput)
				.withInventorySlots(SlotStyle.VANILLA, container.slotSaw)
				.withInventorySlots(SlotStyle.IE_OUTPUT, container.slotOutput)
				.withInventorySlots(SlotStyle.IE_OUTPUT, container.slotOutputTrash)
				.withInventorySlots(SlotStyle.VANILLA, container.playerInventory)
				.withInventoryTitleBar()
				.build();

		addComponents(
				new DecoBarGroup(128+28-16+8, 0)
						.withBar(b -> b.withTemplate(DecoTemplates.rotaryMachineInput(tile.rotary.getStorage(), tile.rotary::getLimits, false)))
						.withBar(b -> b.withTemplate(DecoTemplates.rotaryMachineInput(tile.rotary.getStorage(), tile.rotary::getLimits, true))),

				new DecoImage(66-10-1-14, 42-4)
						.withSize(49, 12)
						.withImageLocation(PROGRESS_ARROW, true)
						.withUV(64, 0, 12, 49, 24),
				this.imageProgress = new DecoImage(66-10-1-14, 42-4)
						.withSize(49, 12)
						.withImageLocation(PROGRESS_ARROW, true)
						.withUV(64, 0, 0, 49, 12)
						.withAnimation(ImageAnimationDirection.LEFT_TO_RIGHT, DecoGuiUtils.getMultiblockProductionSingleProgress(tile))
		);
	}

	@Override
	public void onGuiClosed()
	{
		super.onGuiClosed();
		syncAnimatedParts(tile.vise, false);
	}

	@Override
	@Method(modid = "jei")
	public void onInitJEICompat()
	{
		JEIHelper.addRecipesDecoGuiLink(this.imageProgress, "ii.sawmill");
	}
}
