package pl.pabilo8.immersiveintelligence.client.gui.block;

import blusunrize.immersiveengineering.common.IEContent;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import pl.pabilo8.immersiveintelligence.client.gui.deco.DecoTileGui;
import pl.pabilo8.immersiveintelligence.client.gui.deco.component.DecoComponent.MouseButton;
import pl.pabilo8.immersiveintelligence.client.gui.deco.component.button.DecoButton;
import pl.pabilo8.immersiveintelligence.client.gui.deco.component.button.DecoDropdownDataLetters;
import pl.pabilo8.immersiveintelligence.client.gui.deco.component.collection.DecoDropdown;
import pl.pabilo8.immersiveintelligence.client.gui.deco.component.collection.DecoList;
import pl.pabilo8.immersiveintelligence.client.gui.deco.component.label.DecoLabel;
import pl.pabilo8.immersiveintelligence.client.gui.deco.component.panel.DecoEntryPanelBuilder;
import pl.pabilo8.immersiveintelligence.client.gui.deco.component.visual.DecoImage;
import pl.pabilo8.immersiveintelligence.client.gui.deco.component.visual.DecoImage.ImageAnimationDirection;
import pl.pabilo8.immersiveintelligence.client.gui.deco.util.*;
import pl.pabilo8.immersiveintelligence.common.IIContent;
import pl.pabilo8.immersiveintelligence.common.IIGUI;
import pl.pabilo8.immersiveintelligence.common.block.data_device.DataDeviceUtils;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.tileentity.TileEntityRedstoneDataInterface;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.tileentity.TileEntityRedstoneDataInterface.ConversionMode;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.tileentity.TileEntityRedstoneDataInterface.ConversionSetting;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.tileentity.TileEntityRedstoneDataInterface.OutputStyle;
import pl.pabilo8.immersiveintelligence.common.gui.ContainerRedstoneDataInterface;
import pl.pabilo8.immersiveintelligence.common.util.IIReference;
import pl.pabilo8.immersiveintelligence.common.util.ResLoc;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.EasyCollection;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT.SyncEvents;


/**
 * @author Pabilo8 (pabilo@iiteam.net)
 * @updated 03.04.2026
 * @since 09.02.2020
 */
@DecoTemplate(name = "data_redstone_interface", category = DecoGuiCategory.DATA_TILE)
public class GuiDataRedstoneInterface extends DecoTileGui<TileEntityRedstoneDataInterface, ContainerRedstoneDataInterface>
{
	private static final String KEY = IIReference.GUI_LABEL_KEY+"redstone_data_interface.";

	@DecoResource
	public static ResourceLocation PROGRESS_IMAGE = ResLoc.of(IIReference.RES_II, "gui/data_input_machine");

	@SyncNBT
	public int scroll = 0;
	@SyncNBT(events = SyncEvents.TILE_CLIENT_MESSAGE)
	public EasyCollection<ConversionSetting, NBTTagCompound> dataSettings;
	@SyncNBT(events = SyncEvents.TILE_CLIENT_MESSAGE)
	public EasyCollection<ConversionSetting, NBTTagCompound> redstoneSettings;
	private final boolean redstoneToData;

	private GuiDataRedstoneInterface(EntityPlayer player, TileEntityRedstoneDataInterface tile, boolean redstoneToData)
	{
		super(player, tile, redstoneToData?IIGUI.DATA_REDSTONE_INTERFACE_REDSTONE: IIGUI.DATA_REDSTONE_INTERFACE_DATA);
		this.redstoneToData = redstoneToData;
	}

	public static GuiDataRedstoneInterface getRedstoneGUI(EntityPlayer player, TileEntityRedstoneDataInterface tile)
	{
		return new GuiDataRedstoneInterface(player, tile, true);
	}

	public static GuiDataRedstoneInterface getDataGUI(EntityPlayer player, TileEntityRedstoneDataInterface tile)
	{
		return new GuiDataRedstoneInterface(player, tile, false);
	}

	@Override
	public void onInit()
	{
		//Sync data
		this.dataSettings = tile.dataSettings;
		this.redstoneSettings = tile.redstoneSettings;

		//Create background
		startBackground()
				.withBox(DecoTextures.BG_STEEL, 0, 0, 176+32, 128+8)
				.withTitleBar(IIReference.DESCRIPTION_KEY+(redstoneToData?"redstone_to_data_module": "data_to_redstone_module"))
				.withNextLayer()
				.withBox(DecoTextures.BG_WOODEN, DecoTextures.TEMPLATE_ROUND_WOODEN, 16, 128+8, 176, 92)
				.withFrame(DecoTextures.FRAME_WOODEN_THIN, 4, false, new boolean[]{true, false, false, false})
				.withInventoryTitleBar()

				.withNextLayer()
				.withBox(DecoTextures.BG_STEEL, DecoTextures.TEMPLATE_SQUARE, 0, 8, 32, 120)

				.withInventorySlots(SlotStyle.VANILLA, container.playerInventory)
				.withInventorySlots(SlotStyle.IE_INPUT, container.punchtapeInput)
				.withInventorySlots(SlotStyle.IE_OUTPUT, container.punchtapeOutput)
				.build();

		addLinkTab(IIGUI.DATA_REDSTONE_INTERFACE_REDSTONE, new ItemStack(IEContent.itemWireCoil, 1, 5), "redstone_to_data_module");
		addLinkTab(IIGUI.DATA_REDSTONE_INTERFACE_DATA, IIContent.itemDataWireCoil.getStack(1), "data_to_redstone_module");

		int colorY = redstoneToData?3: 22;
		int variableY = redstoneToData?19: 4;
		int dataLetterX = redstoneToData?20: 38;
		int removeButtonY = redstoneToData?2: 4;

		//Add components
		addComponents(
				new DecoImage(4+2, 12+24+8-2-1)
						.withSize(20, 52)
						.withImageLocation(PROGRESS_IMAGE, true)
						.withUV(64, 0, 0, 20, 52),
				new DecoImage(4+2, 12+24+8-2-1)
						.withSize(20, 52)
						.withImageLocation(PROGRESS_IMAGE, true)
						.withUV(64, 20, 0, 40, 52)
						.withAnimation(ImageAnimationDirection.TOP_TO_BOTTOM, partialTicks ->
								tile.punchtapeReadProgress/100f+(partialTicks*Math.signum(tile.punchtapeReadProgress))/100f
						)
		);

		DecoEntryPanelBuilder<ConversionSetting> row = new DecoEntryPanelBuilder<ConversionSetting>()
				.withHeight(redstoneToData?52: 68)
				.withLabel("color_label", p -> new DecoLabel(fontRenderer, 4, colorY+3)
						.withText(KEY+(redstoneToData?"from.redstone": "to.redstone"))
						.withTranslatedTooltip(KEY+(redstoneToData?"from.redstone": "to.redstone")+".tooltip"))
				.withLabel("variable_label", p -> new DecoLabel(fontRenderer, 4, variableY+3)
						.withText(KEY+(redstoneToData?"to.data": "from.data"))
						.withTranslatedTooltip(KEY+(redstoneToData?"to.data": "from.data")+".tooltip"))
				.withLabel("mode_label", p -> new DecoLabel(fontRenderer, 4, 39)
						.withText(KEY+"mode").withTranslatedTooltip(KEY+"mode.tooltip"))
				.withComponent("color", p -> new DecoDropdown<EnumDyeColor>(68, colorY)
						.withTemplate(DecoTemplates.DYE_COLOR_DROPDOWN)
						.withSize(p.width-90+(redstoneToData?4: 20), 12)
						.withDropdownWidth(92)
						.withSelectedEntry(p.getCurrentElement().getColor())
						.withOnSelectedEntry((oldColor, color) -> p.getCurrentElement().setColor(color)))
				.withComponent("variable", p -> new DecoDropdownDataLetters(p.width-dataLetterX, variableY-2)
						.withSelectedEntry((Character)p.getCurrentElement().getVariable())
						.withOnSelectedEntry((oldVariable, variable) -> p.getCurrentElement().setVariable(variable)))
				.withComponent("mode", p -> new DecoDropdown<ConversionMode>(68, 36)
						.withSize(p.width-90+20, 14)
						.withEntries(ConversionMode.values())
						.withSelectedEntry(p.getCurrentElement().getMode())
						.withOnSelectedEntry((oldValue, value) -> p.getCurrentElement().setMode(value)))
				.withComponent(p -> new DecoButton(p.width-17, removeButtonY)
						.withTemplate(DecoTemplates.ACTION_BUTTON_REMOVE)
						.withOnPressed((gui, button, mouseX, mouseY) -> {
							if(button!=MouseButton.LEFT)
								return false;
							p.getCurrentList().removeEntry(p.getCurrentElement());
							return true;
						}));
		if(!redstoneToData)
			row.withLabel("output_label", p -> new DecoLabel(fontRenderer, 4, 55).withText(KEY+"output.label"))
					.withComponent("output", p -> new DecoDropdown<OutputStyle>(68, 52)
							.withSize(p.width-90+20, 14)
							.withEntries(OutputStyle.values())
							.withSelectedEntry(p.getCurrentElement().getOutputStyle())
							.withOnSelectedEntry((oldValue, value) -> p.getCurrentElement().setOutputStyle(value)));

		EasyCollection<ConversionSetting, NBTTagCompound> settings = redstoneToData?redstoneSettings: dataSettings;
		addComponent(new DecoList<ConversionSetting>(32, 8)
				.withSize(170, 120)
				.withEntries(settings)
				.withCreateAction(() -> settings.size() < DataDeviceUtils.MAX_RULES?new ConversionSetting(): null)
				.withScroll(scroll)
				.withGuiSaveAction(gui -> this.scroll = gui.getScroll())
				.withDisplayFunction(row));
	}
}
