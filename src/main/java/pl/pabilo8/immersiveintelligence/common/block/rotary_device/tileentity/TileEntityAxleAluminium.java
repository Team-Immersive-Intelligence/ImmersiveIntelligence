package pl.pabilo8.immersiveintelligence.common.block.rotary_device.tileentity;

import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.MechanicalDevices;

/**
 * Applies the torque loss for an aluminium axle.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 21.12.2026
 */
public class TileEntityAxleAluminium extends TileEntityAxleBase
{
	@Override
	protected float getTorqueLoss()
	{
		return MechanicalDevices.aluminiumAxleTorqueLoss;
	}
}
