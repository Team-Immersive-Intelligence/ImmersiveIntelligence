package pl.pabilo8.immersiveintelligence.common.gui;

import blusunrize.immersiveengineering.api.IEEnums.SideConfig;
import blusunrize.immersiveengineering.common.gui.IESlot;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Slot;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock0.multiblock.MultiblockSmallChemicalReactor;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock0.tileentity.TileEntitySmallChemicalReactor;
import pl.pabilo8.immersiveintelligence.common.util.gui.ContainerIITileBase;

/**
 * @author Avalon (avalon@iiteam.net)
 * @since 17.11.2026
 */

public class ContainerSmallChemicalReactor extends ContainerIITileBase<TileEntitySmallChemicalReactor>
{
	public final Slot itemInputSlot, itemOutputSlot, catalystSlot;
	public final Slot[] bucketInputSlots, bucketOutputSlots;
	public final Slot[] slotsInput, slotsOutput;

	public ContainerSmallChemicalReactor(EntityPlayer player, TileEntitySmallChemicalReactor tile)
	{
		super(player, tile);

		this.itemInputSlot = addSlot(104, 14, MultiblockSmallChemicalReactor.SLOT_ITEM_INPUT);
		this.catalystSlot = addSlot(122, 56, MultiblockSmallChemicalReactor.SLOT_CATALYST);
		this.itemOutputSlot = addSlot(150, 56, MultiblockSmallChemicalReactor.SLOT_ITEM_OUTPUT, IESlot.Output::new);

		this.bucketInputSlots = new Slot[]{
				addSlot(6, 14, MultiblockSmallChemicalReactor.SLOT_TANK_INPUT_1_BUCKET_INPUT, getFluidContainerSlot(SideConfig.INPUT)),
				addSlot(6, 56, MultiblockSmallChemicalReactor.SLOT_TANK_INPUT_2_BUCKET_INPUT, getFluidContainerSlot(SideConfig.INPUT)),
				addSlot(180, 14, MultiblockSmallChemicalReactor.SLOT_TANK_OUTPUT_1_BUCKET_INPUT, getFluidContainerSlot(SideConfig.OUTPUT))
		};
		this.bucketOutputSlots = new Slot[]{
				addSlot(78, 14, MultiblockSmallChemicalReactor.SLOT_TANK_INPUT_1_BUCKET_OUTPUT, getFluidContainerSlot(SideConfig.OUTPUT)),
				addSlot(78, 56, MultiblockSmallChemicalReactor.SLOT_TANK_INPUT_2_BUCKET_OUTPUT, getFluidContainerSlot(SideConfig.OUTPUT)),
				addSlot(180, 56, MultiblockSmallChemicalReactor.SLOT_TANK_OUTPUT_1_BUCKET_OUTPUT, IESlot.Output::new)
		};
		this.slotsInput = new Slot[]{itemInputSlot, catalystSlot, bucketInputSlots[0], bucketInputSlots[1], bucketInputSlots[2]};
		this.slotsOutput = new Slot[]{itemOutputSlot, bucketOutputSlots[0], bucketOutputSlots[1], bucketOutputSlots[2]};

		addPlayerInventory(player.inventory, 28, 90+4);
	}
}
