package pl.pabilo8.immersiveintelligence.client.gui.block;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.text.TextFormatting;
import pl.pabilo8.immersiveintelligence.api.rotary.IIRotaryUtils;
import pl.pabilo8.immersiveintelligence.client.gui.deco.DecoTileGui;
import pl.pabilo8.immersiveintelligence.client.gui.deco.component.storage.DecoBarGroup;
import pl.pabilo8.immersiveintelligence.client.gui.deco.util.*;
import pl.pabilo8.immersiveintelligence.common.IIGUI;
import pl.pabilo8.immersiveintelligence.common.block.rotary_device.tileentity.TileEntityGearbox;
import pl.pabilo8.immersiveintelligence.common.gui.ContainerGearbox;
import pl.pabilo8.immersiveintelligence.common.util.IIReference;

/**
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 10.07.2019
 */
@DecoTemplate(name = "wooden_gearbox", category = DecoGuiCategory.PRODUCTION_TILE)
public class GuiGearbox extends DecoTileGui<TileEntityGearbox, ContainerGearbox>
{

	public GuiGearbox(EntityPlayer player, TileEntityGearbox tile)
	{
		super(player, tile, IIGUI.GEARBOX);
	}

	//--- Setup ---//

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
				new DecoBarGroup(-4, 0)
						.withBar(b -> b.withTemplate(DecoTemplates.BAR_MECH_TORQUE_INPUT.apply(tile.rotary.getStorage())))
						.withBar(b -> b.withTemplate(DecoTemplates.BAR_MECH_SPEED_INPUT.apply(tile.rotary.getStorage()))),

				new DecoBarGroup(128+28, 0)
						.withBar(b -> b.withTemplate(DecoTemplates.BAR_MECH_TORQUE_OUTPUT.apply(tile.rotary.getStorage())))
						.withBar(b -> b.withTemplate(DecoTemplates.BAR_MECH_SPEED_OUTPUT.apply(tile.rotary.getStorage())))
		);

		addLabel(IIReference.INFO_KEY+"gear_ratio_short", this::getRatio, 24, 48-4)
				.withTranslatedTooltipListener(IIReference.INFO_KEY+"gear_ratio", this::getRatio)
				.withSize(128, 11)
				.withTextColor(DecoColors.TEXT_BRASS)
				.withAlign(DecoAlignment.CENTER);
		addLabel(IIReference.GUI_TOOLTIP_KEY+"rotary.efficiency",
				() -> new String[]{Integer.toString(IIRotaryUtils.getGearTorqueRatio(tile.getInventory()) > 0?
						Math.round(IIRotaryUtils.getGearEfficiency(tile.getInventory())*100): 0)}, 24, 58-4)
				.withSize(128, 9)
				.withAlign(DecoAlignment.CENTER)
				.withTextColor(DecoColors.TEXT_BRASS);
	}

	private String[] getRatio()
	{
		float torque = IIRotaryUtils.getGearTorqueRatio(tile.getInventory());
		float speed = torque > 0?IIRotaryUtils.getGearEfficiency(tile.getInventory())/torque: 0;
		return new String[]{
				TextFormatting.GOLD+(speed%1==0?Integer.toString((int)speed): Float.toString(speed))+TextFormatting.RESET,
				TextFormatting.GOLD+(torque%1==0?Integer.toString((int)torque): Float.toString(torque))+TextFormatting.RESET
		};
	}
}
