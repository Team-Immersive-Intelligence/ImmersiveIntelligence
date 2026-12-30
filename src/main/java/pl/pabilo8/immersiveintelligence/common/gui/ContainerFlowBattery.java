package pl.pabilo8.immersiveintelligence.common.gui;

import net.minecraft.entity.player.EntityPlayer;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock0.tileentity.TileEntityFlowBattery;
import pl.pabilo8.immersiveintelligence.common.util.gui.ContainerIITileBase;

import javax.annotation.Nonnull;

/**
 * Handles the player inventory and power port controls of the Flow Battery.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 23.12.2026
 */
public class ContainerFlowBattery extends ContainerIITileBase<TileEntityFlowBattery>
{
	public ContainerFlowBattery(EntityPlayer player, TileEntityFlowBattery tile)
	{
		super(player, tile);
		addPlayerInventory(player.inventory, 8+16, 90+16+4+8);
	}

	@Override
	public boolean enchantItem(@Nonnull EntityPlayer player, int id)
	{
		if(player.openContainer!=this||!canInteractWith(player)||!tile.formed||id < 0||id >= tile.ports.length)
			return false;
		if(!player.world.isRemote)
			tile.cyclePort(id);
		return true;
	}
}
