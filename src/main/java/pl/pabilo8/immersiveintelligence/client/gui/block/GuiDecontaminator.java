package pl.pabilo8.immersiveintelligence.client.gui.block;

import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.text.TextFormatting;
import pl.pabilo8.immersiveintelligence.client.gui.deco.DecoTileGui;
import pl.pabilo8.immersiveintelligence.client.gui.deco.component.button.DecoButton;
import pl.pabilo8.immersiveintelligence.client.gui.deco.component.panel.DecoPanel;
import pl.pabilo8.immersiveintelligence.client.gui.deco.component.storage.*;
import pl.pabilo8.immersiveintelligence.client.gui.deco.component.visual.DecoImage;
import pl.pabilo8.immersiveintelligence.client.gui.deco.util.*;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Machines.Decontaminator;
import pl.pabilo8.immersiveintelligence.common.IIContent;
import pl.pabilo8.immersiveintelligence.common.IIGUI;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.tileentity.decontaminator.DroneHangar.Bay;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.tileentity.decontaminator.DroneHangar.DecontaminatorDroneState;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.tileentity.decontaminator.TileEntityDecontaminator;
import pl.pabilo8.immersiveintelligence.common.gui.ContainerDecontaminator;
import pl.pabilo8.immersiveintelligence.common.item.ItemIIPlaceholderIcon.Icons;
import pl.pabilo8.immersiveintelligence.common.util.IIColor;
import pl.pabilo8.immersiveintelligence.common.util.IIReference;

import java.util.Collections;

/**
 * Displays drone condition, service fluids and station energy.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 16.12.2026
 */
@DecoTemplate(name = "decontaminator", category = DecoGuiCategory.PRODUCTION_TILE)
public class GuiDecontaminator extends DecoTileGui<TileEntityDecontaminator, ContainerDecontaminator>
{
	public GuiDecontaminator(EntityPlayer player, TileEntityDecontaminator tile)
	{
		super(player, tile, IIGUI.DECONTAMINATOR);
	}

	@Override
	public void onInit()
	{
		//Background
		IIColor dural = IIColor.fromHex("b8bbc5");
		startBackground()
				.withBox(DecoTextures.BG_STEEL_ROUGH, 0, 0, 232, 132)
				.withInventorySlots(SlotStyle.IE_INPUT, container.inputFluidSlot)
				.withInventorySlots(SlotStyle.IE_OUTPUT, container.outputFluidSlot)
				.withTitleBar(tile)
				.withStandaloneFrame(0, 88, 232, 16, DecoTextures.FRAME_WARNING_STRIPE, 6, false, new boolean[]{false, true, true, true}, IIColor.MC_GRAY)
				.withNextLayer()
				.withBox(DecoTextures.BG_STEEL, DecoTextures.TEMPLATE_SQUARE, 0, 108, 232, 32, dural)
				.withNextLayer()
				.withBox(DecoTextures.BG_WOODEN, DecoTextures.TEMPLATE_ROUND_WOODEN, 28, 140, 176, 92)
				.withInventorySlots(SlotStyle.VANILLA, container.playerInventory)
				.withInventoryTitleBar()
				.build();

		//Drone status cards
		for(int i = 0; i < tile.hangar.bays.length; i++)
		{
			Bay bay = tile.hangar.bays[i];
			DecoPanel panel = addComponent(new DecoPanel(i*60-3, 16)
					.withSize(58, 86)
					.withBackground(DecoTextures.BG_SHEETMETAL)
					.withBackgroundMask(DecoTextures.TEMPLATE_SQUARE)
					.withBackgroundColor(dural)
			);

			//Drone number
			panel.addComponents(
					new DecoItemStackDisplay(13, -5)
							.withSize(32, 28)
							.withStack(IIContent.itemPlaceholderIcon.getStack(Icons.DECONTAMINATOR_DRONE))
							.withBackgroundTexture(DecoSprite.atlasSprite(DecoTextures.SLOT_IE, 32, true))
							.withTranslatedTooltip("entity.decontaminator_drone.name"),
					new DecoButton(21, 18)
							.withSize(16, 16)
							.withText(Integer.toString(i+1))
							.withIconAlignment(DecoAlignment.CENTER)
							.withBackground(DecoTextures.BAR_ICON_BACKGROUND)
							.withPadding(1, 3, 0, 0)
							.withTextColor(IIReference.COLOR_IMMERSIVE_ORANGE_DARK, IIReference.COLOR_IMMERSIVE_ORANGE_DARK),

					//Supply bar group
					new DecoBarGroup(3, 34)
							.withHorizontalMode(true)
							.withSpacing()
							.withBar(bar -> bar.withSize(52, 10).withTemplate(DecoTemplates.BAR_ARMOR_INTEGRITY)
									.withLimits(0, Decontaminator.droneHealth, () -> bay.health)
									.withSmoothAnimation()
							)
							.withBar(bar -> bar.withSize(52, 10)
									.withIconLocation(DecoTextures.ICON_FLUID)
									.withColors(DecoColors.REACTIVE_ARMOR_INTEGRITY_1, DecoColors.REACTIVE_ARMOR_INTEGRITY_2)
									.withValueTooltip("decontaminator.fluid", DecoBar.BarTooltipFormat.VALUE_TO_MAX, TextFormatting.GOLD)
									.withLimits(0, Decontaminator.droneTank, bay.tank::getFluidAmount)
									.withSmoothAnimation()
							)
							.withBar(bar -> bar.withSize(52, 10)
									.withTemplate(DecoTemplates.BAR_ELECTRIC_ENERGY_BASE)
									.withLimits(0, Decontaminator.droneEnergy, () -> bay.energy)
									.withSmoothAnimation()
							)
							.withVisibility(() -> bay.health==Decontaminator.droneHealth),

					//Show service progress
					new DecoProgressRing(17, 39)
							.withSize(24, 24)
							.withColor(IIReference.COLOR_GOLD)
							.withLimits(0, 100, () -> bay.state==DecontaminatorDroneState.REPLACING?
									(int)(100*bay.progress(tile.getWorld().getTotalWorldTime(), 0)):
									bay.health*100/Decontaminator.droneHealth)
							.withVisibility(() -> bay.health < Decontaminator.droneHealth)
							.withOnTooltip(ring -> Collections.singleton(I18n.format(IIReference.GUI_TOOLTIP_KEY+
											(bay.state==DecontaminatorDroneState.REPLACING?"decontaminator.building": "decontaminator.condition"),
									(int)(ring.getProgress()*100)))
							),
					new DecoImage(21, 43)
							.withSize(16, 16)
							.withImageLocation(IIReference.RES_TEXTURES_ITEM.with("tools/wrench.png"))
							.withVisibility(() -> bay.health < Decontaminator.droneHealth)
			);
		}

		//Station Supplies
		addComponents(
				new DecoFluidTank(29, 112)
						.withSize(60, 22)
						.withFluidTank(tile.tank),
				new DecoBarGroup(134, 111)
						.withHorizontalMode(true)
						.withBar(decoBar -> decoBar
								.withSize(92, 12)
								.withTemplate(DecoTemplates.BAR_ELECTRIC_ENERGY.apply(tile.energyStorage))
						)
						.withBar(decoBar -> decoBar
								.withSize(92, 12)
								.withTemplate(DecoTemplates.BAR_STRUCTURAL_INTEGRITY_BASE)
								.withLimits(0, 650, () -> 650)
						)
		);
	}
}
