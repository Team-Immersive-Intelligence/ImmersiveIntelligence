package pl.pabilo8.immersiveintelligence.client.gui.block;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import pl.pabilo8.immersiveintelligence.client.gui.deco.DecoTileGui;
import pl.pabilo8.immersiveintelligence.client.gui.deco.component.storage.DecoBarGroup;
import pl.pabilo8.immersiveintelligence.client.gui.deco.component.storage.DecoFluidTank;
import pl.pabilo8.immersiveintelligence.client.gui.deco.component.storage.DecoItemStackDisplay;
import pl.pabilo8.immersiveintelligence.client.gui.deco.util.*;
import pl.pabilo8.immersiveintelligence.client.util.amt.AMTUtils;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Machines.SteamEngine;
import pl.pabilo8.immersiveintelligence.common.IIGUI;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.wooden_multiblock.tileentity.TileEntitySteamEngine;
import pl.pabilo8.immersiveintelligence.common.gui.ContainerSteamEngine;
import pl.pabilo8.immersiveintelligence.common.util.IIReference;

/**
 * Shows the Steam Engine's fuel, temperature and fluid tank.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @updated 08.12.2026
 * @since 07.12.2026
 */
@DecoTemplate(name = "steam_engine", category = DecoGuiCategory.PRODUCTION_TILE)
public class GuiSteamEngine extends DecoTileGui<TileEntitySteamEngine, ContainerSteamEngine>
{
	public GuiSteamEngine(EntityPlayer player, TileEntitySteamEngine tile)
	{
		super(player, tile, IIGUI.STEAM_ENGINE);
	}

	@Override
	public void onInit()
	{
		startBackground()
				.withBox(DecoTextures.BG_BRICKS, DecoTextures.TEMPLATE_ROUND, 0, 0, 176, 76+4)
				.withFrame(DecoTextures.FRAME_STEEL_THIN, 4, false)
				.withTitleBar(tile)
				.withNextLayer()
				.withBox(DecoTextures.BG_WOODEN, DecoTextures.TEMPLATE_SQUARE_WOODEN, 4, 4, 16, 56+8+4+2)
				.withBox(DecoTextures.BG_WOODEN, DecoTextures.TEMPLATE_FUZZY, 4+16, 4, 92+24+4-16, 56+8+4+2)
				.withStandaloneFrame(6, 8, 92+24, 56+8, DecoTextures.FRAME_CORNERS_BRASS, 4, true)
				.withInventorySlots(SlotStyle.IE_INPUT, container.fuel, container.bucketInput)
				.withInventorySlots(SlotStyle.IE_OUTPUT, container.bucketOutput)
				.withNextLayer()
				.withBox(DecoTextures.BG_WOODEN, DecoTextures.TEMPLATE_ROUND_WOODEN, 0, 76+4, 176, 92-8)
				.withInventorySlots(SlotStyle.VANILLA, container.playerInventory)
				.withInventoryTitleBar()
				.build();

		addComponents(
				new DecoFluidTank(56-12, 17-4)
						.withSize(24, 56)
						.withFluidTank(tile.fluidTank)
						.withColorMarker(IIReference.COLOR_ENGINEERS_BLUE),
				new DecoBarGroup(143, 4)
						.withHeight(42)
						.withBar(bar -> bar
								.withTemplate(DecoTemplates.BAR_TEMPERATURE_BASE)
								.withLimits(0, Math.max(1000, TileEntitySteamEngine.getFullOutputTemperature()), tile::getTemperature)
								.withLowerRequirement(SteamEngine.minimumTemperature)
								.withUpperRequirement(TileEntitySteamEngine.getFullOutputTemperature())
						)
						.withBar(bar -> bar.withTemplate(DecoTemplates.BAR_MECH_TORQUE_OUTPUT.apply(tile.rotation)))
						.withBar(bar -> bar.withTemplate(DecoTemplates.BAR_MECH_SPEED_OUTPUT.apply(tile.rotation))),
				new DecoItemStackDisplay(container.fuel.xPos, container.fuel.yPos)
						.withStack(ItemStack.EMPTY)
						.withBackgroundTexture(DecoSprite.atlasSprite(DecoTextures.SLOT_IE, 32, true))
						.withProgressBar(partialTicks -> tile.maxBurnTicks==0?0: AMTUtils.getAnimationProgress(tile.burnTicks, tile.maxBurnTicks, false, partialTicks),
								IIReference.COLOR_GUI_BRASS, IIReference.COLOR_IMMERSIVE_ORANGE
						)

		);
	}
}
