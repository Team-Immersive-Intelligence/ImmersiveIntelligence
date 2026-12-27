package pl.pabilo8.immersiveintelligence.client.gui.block;

import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.fml.common.Optional.Method;
import pl.pabilo8.immersiveintelligence.client.gui.deco.DecoTileGui;
import pl.pabilo8.immersiveintelligence.client.gui.deco.component.button.DecoButton;
import pl.pabilo8.immersiveintelligence.client.gui.deco.component.label.DecoLabel;
import pl.pabilo8.immersiveintelligence.client.gui.deco.component.storage.DecoBar;
import pl.pabilo8.immersiveintelligence.client.gui.deco.component.storage.DecoFluidTank;
import pl.pabilo8.immersiveintelligence.client.gui.deco.component.visual.DecoImage;
import pl.pabilo8.immersiveintelligence.client.gui.deco.util.*;
import pl.pabilo8.immersiveintelligence.common.IIGUI;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock0.tileentity.TileEntityFlowBattery;
import pl.pabilo8.immersiveintelligence.common.gui.ContainerFlowBattery;
import pl.pabilo8.immersiveintelligence.common.util.IIReference;
import pl.pabilo8.immersiveintelligence.common.util.ResLoc;

import java.util.Locale;

/**
 * Shows both electrolyte tanks and the four power port controls.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 23.12.2026
 */
@DecoTemplate(name = "flow_battery", category = DecoGuiCategory.PRODUCTION_TILE)
public class GuiFlowBattery extends DecoTileGui<TileEntityFlowBattery, ContainerFlowBattery>
{
	@DecoResource
	public static ResLoc TEXTURE = IIReference.RES_II.with("gui/flow_battery");

	private static final String KEY = "desc.immersiveintelligence.flow_battery.";
	private DecoBar energy;

	public GuiFlowBattery(EntityPlayer player, TileEntityFlowBattery tile)
	{
		super(player, tile, IIGUI.FLOW_BATTERY);
	}

	@Override
	public void onInit()
	{
		startBackground()

				.withBox(DecoTextures.BG_STEEL, 56, 2, 72+24, 78+8)
				.withFrame(DecoTextures.FRAME_STEEL, 6, false)
				.withTitleBar(tile)
				.withNextLayer()
				.withBox(DecoTextures.BG_STEEL, 0, 78+8, 208, 24)
				.withNextLayer()

				.withBox(DecoTextures.BG_WOODEN, DecoTextures.TEMPLATE_ROUND_WOODEN, 16, 80+16+8, 176, 92)
				.withInventorySlots(SlotStyle.VANILLA, container.playerInventory)
				.withInventoryTitleBar()
				.build();

		addComponents(
				new DecoImage(2, 72-4+2)
						.withSize(48, 16)
						.withImageLocation(TEXTURE, true)
						.withUV(64, 0, 0, 48, 16),
				new DecoImage(56+72+24+4, 72-4+2)
						.withSize(48, 16)
						.withImageLocation(TEXTURE, true)
						.withUV(64, 0, 0, 48, 16),

				new DecoFluidTank(2+2, 2).withSize(48-4, 72-2-2).withFluidTank(tile.tankInert),
				new DecoFluidTank(56+72+24+4+2, 2).withSize(48-4, 72-2-2).withFluidTank(tile.tankActive),

				energy = new DecoBar(54+16-8, 64+16-12)
						.withSize(68+16, 12)
						.withTemplate(DecoTemplates.BAR_ELECTRIC_ENERGY.apply(tile.energyStorage))
						.withHorizontalMode(true),

				new DecoBar(8, 64+16-12+24-1)
						.withSize(68+16+8, 12)
						.withTemplate(DecoTemplates.BAR_ELECTRIC_ENERGY_INPUT)
						.withHorizontalMode(true),
				new DecoBar(208-68-16-4-8, 64+16-12+24-1)
						.withSize(68+16+8, 12)
						.withTemplate(DecoTemplates.BAR_ELECTRIC_ENERGY_OUTPUT)
						.withHorizontalMode(true)
		);


		for(int i = 0; i < tile.ports.length; i++)
		{
			int port = i;
			addComponent(new DecoButton(57+8, 5+6+i*14)
					.withSize(18, 13)
					.withRawText(Integer.toString(i+1))
					.withTranslatedTooltip(I18n.format(KEY+"port", i+1))
					.withOnLMBPressed(() -> mc.playerController.sendEnchantPacket(container.windowId, port)));
			addLabel(new DecoLabel(fontRenderer, 79+8, 5+9+i*14)
					.withWidth(42)
					.withTextListener(() -> I18n.format(KEY+tile.getPort(port).name().toLowerCase(Locale.ROOT))));
		}
	}

	@Override
	@Method(modid = "jei")
	public void onInitJEICompat()
	{
		//JEIHelper.addRecipesDecoGuiLink(energy, "ii.flow_battery");
	}
}
