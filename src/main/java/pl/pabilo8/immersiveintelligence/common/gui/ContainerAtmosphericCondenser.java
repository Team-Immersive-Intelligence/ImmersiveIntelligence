package pl.pabilo8.immersiveintelligence.common.gui;

import blusunrize.immersiveengineering.common.gui.IESlot;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Slot;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock0.tileentity.TileEntityAtmosphericCondenser;
import pl.pabilo8.immersiveintelligence.common.util.gui.ContainerIITileBase;

/**
 * @author Avalon (avalon@iiteam.net)
 * @updated 16.12.2026
 * @since 04.11.2026
 */

public class ContainerAtmosphericCondenser extends ContainerIITileBase<TileEntityAtmosphericCondenser>
{
	public final Slot[] bucketInputSlots, bucketOutputSlots;

	public ContainerAtmosphericCondenser(EntityPlayer player, TileEntityAtmosphericCondenser tile)
	{
		super(player, tile);

		bucketInputSlots = new Slot[3];
		bucketOutputSlots = new Slot[3];
		for(int i = 0; i < bucketInputSlots.length; i++)
		{
			int x = 149+28*i;
			bucketInputSlots[i] = addSlot(x, 8+4+1, 2*i);
			bucketOutputSlots[i] = addSlot(x, 86+4-1+1, 2*i+1, IESlot.Output::new);
		}
		addPlayerInventory(player.inventory, 36, 120+4);
	}
}
