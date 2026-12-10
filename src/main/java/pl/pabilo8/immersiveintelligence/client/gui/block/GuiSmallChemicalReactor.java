package pl.pabilo8.immersiveintelligence.client.gui.block;

import net.minecraft.entity.player.EntityPlayer;
import pl.pabilo8.immersiveintelligence.client.gui.deco.DecoTileGui;
import pl.pabilo8.immersiveintelligence.client.gui.deco.component.storage.DecoBar;
import pl.pabilo8.immersiveintelligence.client.gui.deco.component.storage.DecoFluidTank;
import pl.pabilo8.immersiveintelligence.client.gui.deco.util.DecoGuiCategory;
import pl.pabilo8.immersiveintelligence.client.gui.deco.util.DecoTemplates;
import pl.pabilo8.immersiveintelligence.client.gui.deco.util.DecoTemplate;
import pl.pabilo8.immersiveintelligence.client.gui.deco.util.DecoTextures;
import pl.pabilo8.immersiveintelligence.client.gui.deco.util.SlotStyle;
import pl.pabilo8.immersiveintelligence.common.IIGUI;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock0.tileentity.TileEntitySmallChemicalReactor;
import pl.pabilo8.immersiveintelligence.common.gui.ContainerSmallChemicalReactor;

/**
 * @author Avalon (avalon@iiteam.net)
 * @since 17.11.2026
 */

@DecoTemplate(name = "small_chemical_reactor", category = DecoGuiCategory.PRODUCTION_TILE)
public class GuiSmallChemicalReactor extends DecoTileGui<TileEntitySmallChemicalReactor, ContainerSmallChemicalReactor>
{
	public GuiSmallChemicalReactor(EntityPlayer player, TileEntitySmallChemicalReactor tile)
	{
		super(player, tile, IIGUI.SMALL_CHEMICAL_REACTOR);
	}

	@Override
	public void onInit()
	{
		startBackground()
				.withBox(DecoTextures.BG_STEEL, 0, 0, 200, 80)
				.withTitleBar(tile)
				.withInventorySlots(SlotStyle.IE_CUSTOM1, container.bucketInputSlots[0])
				.withInventorySlots(SlotStyle.IE_CUSTOM2, container.bucketInputSlots[1])
				.withInventorySlots(SlotStyle.IE_INPUT, container.bucketInputSlots[2])
				.withInventorySlots(SlotStyle.IE_CUSTOM8, container.itemInputSlot)
				.withInventorySlots(SlotStyle.IE_CUSTOM3, container.catalystSlot)
				.withInventorySlots(SlotStyle.IE_OUTPUT, container.slotsOutput)
				.withNextLayer()
				.withBox(DecoTextures.BG_WOODEN, DecoTextures.TEMPLATE_ROUND_WOODEN, 12, 80, 176, 88)
				.withInventorySlots(SlotStyle.VANILLA, container.playerInventory)
				.withInventoryTitleBar()
				.build();

		addComponents(
				new DecoBar(192, 0)
						.withTemplate(DecoTemplates.BAR_ELECTRIC_ENERGY.apply(tile.energyStorage)),
				new DecoFluidTank(26, 12)
						.withSize(24, 58)
						.withFluidTank(tile.tankInput1),
				new DecoFluidTank(74, 12)
						.withSize(24, 58)
						.withFluidTank(tile.tankInput2),
				new DecoFluidTank(142, 12)
						.withSize(24, 58)
						.withFluidTank(tile.tankOutput1)
		);
	}
}
