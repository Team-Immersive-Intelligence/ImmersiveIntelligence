package pl.pabilo8.immersiveintelligence.client.gui.block;

import net.minecraft.entity.player.EntityPlayer;
import pl.pabilo8.immersiveintelligence.api.rotary.IIRotaryUtils;
import pl.pabilo8.immersiveintelligence.client.gui.deco.DecoTileGui;
import pl.pabilo8.immersiveintelligence.client.gui.deco.component.storage.DecoBarGroup;
import pl.pabilo8.immersiveintelligence.client.gui.deco.util.*;
import pl.pabilo8.immersiveintelligence.common.IIGUI;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.wooden_multiblock.tileentity.TileEntitySkyCartStation;
import pl.pabilo8.immersiveintelligence.common.gui.ContainerSkycartStation;
import pl.pabilo8.immersiveintelligence.common.util.IIReference;

/**
 * @author Pabilo8 (pabilo@iiteam.net)
 * @author Avalon (avalon@iiteam.net)
 * @updated 27.08.2025
 * @ii-approved 0.3.1
 * @since 10.07.2019
 */
@DecoTemplate(name = "skycart_station", category = DecoGuiCategory.PRODUCTION_TILE)
public class GuiSkycartStation extends DecoTileGui<TileEntitySkyCartStation, ContainerSkycartStation>
{
	public GuiSkycartStation(EntityPlayer player, TileEntitySkyCartStation tile)
	{
		super(player, tile, IIGUI.SKYCART_STATION);
	}

	@Override
	public void onInit()
	{
		startBackground()
				.withBox(DecoTextures.BG_WOODEN, DecoTextures.TEMPLATE_ROUND_WOODEN, 0, 0, 176, 76)
				.withStandaloneFrame(24, 12, 128, 64-8, DecoTextures.FRAME_CORNERS_BRASS, 4, true)
				.withTitleBar(tile)
				.withBox(DecoTextures.BG_WOODEN, DecoTextures.TEMPLATE_ROUND_WOODEN, 0, 76, 176, 92)
				.withInventorySlots(SlotStyle.VANILLA, container.inventorySlots)
				.withInventoryTitleBar()
				.build();

		addComponents(
				new DecoBarGroup(128+28, 0)
						.withBar(b -> b.withTemplate(DecoTemplates.rotaryMachineInput(tile.rotary.getStorage(), tile.rotary::getLimits, false)))
						.withBar(b -> b.withTemplate(DecoTemplates.rotaryMachineInput(tile.rotary.getStorage(), tile.rotary::getLimits, true)))
		);

		addLabel(IIReference.GUI_TOOLTIP_KEY+"rotary.efficiency",
				() -> new String[]{Integer.toString(Math.round(IIRotaryUtils.getGearEfficiency(tile.getInventory(), 0, TileEntitySkyCartStation.GEAR_SLOTS)*100))},
				24, 48)
				.withSize(128, 11)
				.withTextColor(DecoColors.TEXT_BRASS)
				.withAlign(DecoAlignment.CENTER);
	}


}
