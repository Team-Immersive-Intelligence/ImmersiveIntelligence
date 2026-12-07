package pl.pabilo8.immersiveintelligence.common.gui;

import net.minecraft.entity.player.EntityPlayer;
import pl.pabilo8.immersiveintelligence.common.block.data_device.tileentity.TileEntityDataRedstoneConnector;
import pl.pabilo8.immersiveintelligence.common.util.gui.ContainerIITileBase;

/**
 * Supplies the player inventory to the Data-Redstone Connector screen.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 02.12.2026
 */
public class ContainerDataRedstoneConnector extends ContainerIITileBase<TileEntityDataRedstoneConnector>
{
	public static final int MACHINE_HEIGHT = 96;

	public ContainerDataRedstoneConnector(EntityPlayer player, TileEntityDataRedstoneConnector tile)
	{
		super(player, tile);
		addPlayerInventory(player.inventory, 8, MACHINE_HEIGHT+13);
	}
}
