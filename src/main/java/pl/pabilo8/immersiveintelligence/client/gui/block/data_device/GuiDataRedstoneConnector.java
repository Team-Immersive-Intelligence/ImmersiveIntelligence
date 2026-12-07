package pl.pabilo8.immersiveintelligence.client.gui.block.data_device;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.nbt.NBTTagCompound;
import pl.pabilo8.immersiveintelligence.client.gui.deco.DecoTileGui;
import pl.pabilo8.immersiveintelligence.client.gui.deco.component.button.DecoDropdownDataLetters;
import pl.pabilo8.immersiveintelligence.client.gui.deco.component.button.DecoSwitch;
import pl.pabilo8.immersiveintelligence.client.gui.deco.component.collection.DecoDropdown;
import pl.pabilo8.immersiveintelligence.client.gui.deco.component.label.DecoLabel;
import pl.pabilo8.immersiveintelligence.client.gui.deco.util.*;
import pl.pabilo8.immersiveintelligence.common.IIGUI;
import pl.pabilo8.immersiveintelligence.common.block.data_device.tileentity.TileEntityDataRedstoneConnector;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.tileentity.TileEntityRedstoneDataInterface.ConversionMode;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.tileentity.TileEntityRedstoneDataInterface.ConversionSetting;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.tileentity.TileEntityRedstoneDataInterface.OutputStyle;
import pl.pabilo8.immersiveintelligence.common.gui.ContainerDataRedstoneConnector;
import pl.pabilo8.immersiveintelligence.common.util.IIReference;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.EasyNBT;

import static pl.pabilo8.immersiveintelligence.common.gui.ContainerDataRedstoneConnector.MACHINE_HEIGHT;

/**
 * Edits the direction, conversion rule and output style of a Data-Redstone Connector.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 02.12.2026
 */
@DecoTemplate(name = "data_redstone_connector", category = DecoGuiCategory.DATA_TILE)
public class GuiDataRedstoneConnector extends DecoTileGui<TileEntityDataRedstoneConnector, ContainerDataRedstoneConnector>
{
	private static final String KEY = IIReference.GUI_LABEL_KEY+"redstone_data_interface.";
	private final ConversionSetting rule = new ConversionSetting();
	private NBTTagCompound originalRule;
	private boolean redstoneToData, originalDirection;

	public GuiDataRedstoneConnector(EntityPlayer player, TileEntityDataRedstoneConnector tile)
	{
		super(player, tile, IIGUI.DATA_REDSTONE_CONNECTOR);
	}

	@Override
	public void onInit()
	{
		if(originalRule==null)
		{
			originalRule = tile.rule.serializeNBT();
			rule.deserializeNBT(originalRule);
			redstoneToData = originalDirection = tile.redstoneToData;
		}

		startBackground()
				.withBox(DecoTextures.BG_STEEL, 0, 0, 176, MACHINE_HEIGHT)
				.withTitleBar(tile)
				.withNextLayer()
				.withBox(DecoTextures.BG_WOODEN, DecoTextures.TEMPLATE_ROUND_WOODEN, 0, MACHINE_HEIGHT, 176, 92)
				.withInventorySlots(SlotStyle.VANILLA, container.playerInventory)
				.withInventoryTitleBar()
				.build();

		DecoSwitch direction = new DecoSwitch(8, 8).withCurrentState(redstoneToData);
		DecoLabel outputLabel = new DecoLabel(fontRenderer, 8, 79).withText(KEY+"output.label");
		DecoDropdown<OutputStyle> output = new DecoDropdown<OutputStyle>(76, 76)
				.withSize(92, 14)
				.withEntries(OutputStyle.values())
				.withSelectedEntry(rule.getOutputStyle())
				.withOnSelectedEntry((oldStyle, style) -> rule.setOutputStyle(style));
		direction.withOnToggle(state -> {
			redstoneToData = state;
			updateDirection(direction, outputLabel, output);
		});
		updateDirection(direction, outputLabel, output);

		addLabel(new DecoLabel(fontRenderer, 8, 27).withText(KEY+"mode"));
		addLabel(new DecoLabel(fontRenderer, 8, 44).withText(KEY+"signal_color"));
		addLabel(new DecoLabel(fontRenderer, 8, 61).withText(KEY+"variable"));
		addLabel(outputLabel);
		addComponents(direction,
				new DecoDropdown<ConversionMode>(76, 24)
						.withSize(92+4, 14)
						.withEntries(ConversionMode.values())
						.withSelectedEntry(rule.getMode())
						.withOnSelectedEntry((oldMode, mode) -> rule.setMode(mode)),
				new DecoDropdown<EnumDyeColor>(76, 41)
						.withTemplate(DecoTemplates.DYE_COLOR_DROPDOWN)
						.withSize(92+4, 12)
						.withSelectedEntry(rule.getColor())
						.withOnSelectedEntry((oldColor, color) -> rule.setColor(color)),
				new DecoDropdownDataLetters(76, 58-1)
						.withSize(18, 18)
						.withSelectedEntry((Character)rule.getVariable())
						.withOnSelectedEntry((oldVariable, variable) -> rule.setVariable(variable)),
				output);
	}

	private void updateDirection(DecoSwitch direction, DecoLabel outputLabel, DecoDropdown<OutputStyle> output)
	{
		direction.withText(KEY+(redstoneToData?"direction.redstone_to_data": "direction.data_to_redstone")).withSize(160, 12);
		outputLabel.visible = output.visible = output.enabled = !redstoneToData;
	}

	@Override
	protected EasyNBT onSaveTileData()
	{
		NBTTagCompound updated = rule.serializeNBT();
		if(redstoneToData==originalDirection&&updated.equals(originalRule))
			return EasyNBT.newNBT();
		return EasyNBT.newNBT().withBoolean("redstoneToData", redstoneToData).withSerializable("rule", rule);
	}
}
