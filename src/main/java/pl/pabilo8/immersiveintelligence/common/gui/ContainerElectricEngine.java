package pl.pabilo8.immersiveintelligence.common.gui;

import net.minecraft.entity.player.EntityPlayer;
import pl.pabilo8.immersiveintelligence.common.block.rotary_device.tileentity.TileEntityElectricEngine;
import pl.pabilo8.immersiveintelligence.common.util.gui.ContainerIITileBase;

/**
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 10.12.2026
 */
public class ContainerElectricEngine extends ContainerIITileBase<TileEntityElectricEngine>
{
	public ContainerElectricEngine(EntityPlayer player, TileEntityElectricEngine tile)
	{
		super(player, tile);
		addPlayerInventory(player.inventory, 8, 87);
	}
}
