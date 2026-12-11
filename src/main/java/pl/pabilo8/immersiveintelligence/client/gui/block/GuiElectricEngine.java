package pl.pabilo8.immersiveintelligence.client.gui.block;

import net.minecraft.entity.player.EntityPlayer;
import pl.pabilo8.immersiveintelligence.client.gui.deco.DecoTileGui;
import pl.pabilo8.immersiveintelligence.client.gui.deco.component.button.DecoSlider;
import pl.pabilo8.immersiveintelligence.client.gui.deco.component.storage.DecoBar;
import pl.pabilo8.immersiveintelligence.client.gui.deco.component.storage.DecoBarGroup;
import pl.pabilo8.immersiveintelligence.client.gui.deco.util.*;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Machines.ElectricEngine;
import pl.pabilo8.immersiveintelligence.common.IIGUI;
import pl.pabilo8.immersiveintelligence.common.block.rotary_device.tileentity.TileEntityElectricEngine;
import pl.pabilo8.immersiveintelligence.common.gui.ContainerElectricEngine;
import pl.pabilo8.immersiveintelligence.common.network.IIPacketHandler;
import pl.pabilo8.immersiveintelligence.common.network.messages.MessageIITileSync;
import pl.pabilo8.immersiveintelligence.common.util.IIReference;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT.SyncEvents;

import java.util.Locale;

/**
 * Shows Electric Engine output and sets the electrical input and gearing.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 10.12.2026
 */
@DecoTemplate(name = "electric_engine", category = DecoGuiCategory.PRODUCTION_TILE)
public class GuiElectricEngine extends DecoTileGui<TileEntityElectricEngine, ContainerElectricEngine>
{
	@SyncNBT(events = SyncEvents.TILE_CLIENT_MESSAGE)
	public int inputPower;
	@SyncNBT(events = SyncEvents.TILE_CLIENT_MESSAGE)
	public float torqueSpeedRatio;

	public GuiElectricEngine(EntityPlayer player, TileEntityElectricEngine tile)
	{
		super(player, tile, IIGUI.ELECTRIC_ENGINE);
	}

	//--- Setup ---//

	@Override
	public void onInit()
	{
		//Set variables
		this.inputPower = tile.inputPower;
		this.torqueSpeedRatio = tile.torqueSpeedRatio;

		//Background
		startBackground()
				.withBox(DecoTextures.BG_WOODEN, DecoTextures.TEMPLATE_ROUND_WOODEN, 0, 0, 176, 76)
				.withStandaloneFrame(24-6-4, 12-2-4, 128+4+4+4, 60+4, DecoTextures.FRAME_CORNERS_BRASS, 4, true)
				.withTitleBar(tile)
				.withBox(DecoTextures.BG_WOODEN, DecoTextures.TEMPLATE_ROUND_WOODEN, 0, 76, 176, 92)
				.withInventorySlots(SlotStyle.VANILLA, container.inventorySlots)
				.withInventoryTitleBar()
				.build();

		addComponents(
				//Input power (IF) slider
				new DecoSlider(32-4, 29-2-2)
						.withSize(112, 12)
						.withValue(inputPower)
						.withRange(0, ElectricEngine.maxInputPower)
						.withOnValueChanged(value -> {
							this.inputPower = value.intValue();
							IIPacketHandler.sendToServer(new MessageIITileSync(tile, this.onSaveTileData()));
						}),
				//Torque ratio slider
				new DecoSlider(32-4, 56-2-2)
						.withSize(112, 12)
						.withRange(ElectricEngine.minRatio, ElectricEngine.maxRatio)
						.withOnValueChanged(value -> {
							torqueSpeedRatio = value;
							IIPacketHandler.sendToServer(new MessageIITileSync(tile, this.onSaveTileData()));
						}),
				//Rotary bars
				new DecoBarGroup(156, 0)
						.withBar(bar -> bar.withTemplate(DecoTemplates.BAR_MECH_TORQUE_OUTPUT.apply(tile.rotary.getStorage())))
						.withBar(bar -> bar.withTemplate(DecoTemplates.BAR_MECH_SPEED_OUTPUT.apply(tile.rotary.getStorage()))),
				//Energy bar
				new DecoBar(-2, 0).withTemplate(DecoTemplates.BAR_ELECTRIC_ENERGY.apply(tile.energy))
		);
		addLabel(IIReference.GUI_TOOLTIP_KEY+"energy.input", () -> new String[]{Integer.toString(inputPower)}, 24-4, 16-4-2)
				.withSize(128, 11)
				.withTextColor(DecoColors.TEXT_BRASS)
				.withAlign(DecoAlignment.CENTER);
		addLabel(IIReference.INFO_KEY+"gear_ratio_short", this::getRatio, 24-4, 43-4-2)
				.withTranslatedTooltipListener(IIReference.INFO_KEY+"gear_ratio", this::getRatio)
				.withSize(128, 11)
				.withTextColor(DecoColors.TEXT_BRASS)
				.withAlign(DecoAlignment.CENTER);
	}

	private String[] getRatio()
	{
		return new String[]{
				String.format(Locale.ROOT, "%.2f", torqueSpeedRatio < 1?1/torqueSpeedRatio: 1),
				String.format(Locale.ROOT, "%.2f", torqueSpeedRatio >= 1?torqueSpeedRatio: 1)
		};
	}
}
