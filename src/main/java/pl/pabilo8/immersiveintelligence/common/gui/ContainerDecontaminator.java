package pl.pabilo8.immersiveintelligence.common.gui;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Slot;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.tileentity.decontaminator.TileEntityDecontaminator;
import pl.pabilo8.immersiveintelligence.common.util.gui.ContainerIITileBase;

/**
 * Provides the two fluid container slots and the player inventory.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 16.12.2026
 */
public class ContainerDecontaminator extends ContainerIITileBase<TileEntityDecontaminator>
{
	public final Slot inputFluidSlot, outputFluidSlot;

	public ContainerDecontaminator(EntityPlayer player, TileEntityDecontaminator tile)
	{
		super(player, tile);

		//Fluid container slots
		inputFluidSlot = addSlot(8, 115, 0);
		outputFluidSlot = addSlot(94, 115, 1);

		//Player inventory
		addPlayerInventory(player.inventory, 36, 153);
	}
}
