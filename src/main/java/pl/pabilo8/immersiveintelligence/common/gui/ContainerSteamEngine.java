package pl.pabilo8.immersiveintelligence.common.gui;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Slot;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.wooden_multiblock.multiblock.MultiblockSteamEngine;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.wooden_multiblock.tileentity.TileEntitySteamEngine;
import pl.pabilo8.immersiveintelligence.common.util.gui.ContainerIITileBase;

/**
 * Provides the Steam Engine fuel and water container slots.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 07.12.2026
 */
public class ContainerSteamEngine extends ContainerIITileBase<TileEntitySteamEngine>
{
	public final Slot fuel, bucketInput, bucketOutput;

	public ContainerSteamEngine(EntityPlayer player, TileEntitySteamEngine tile)
	{
		super(player, tile);
		fuel = addSlot(116-32-8, 22+16-4, MultiblockSteamEngine.SLOT_FUEL);
		bucketInput = addSlot(29-8, 19, MultiblockSteamEngine.SLOT_BUCKET_IN);
		bucketOutput = addSlot(29-8, 45, MultiblockSteamEngine.SLOT_BUCKET_OUT);
		addPlayerInventory(player.inventory, 8, 87);
	}
}
