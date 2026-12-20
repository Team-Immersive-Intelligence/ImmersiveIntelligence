package pl.pabilo8.immersiveintelligence.common.block.rotary_device.tileentity;

import blusunrize.immersiveengineering.api.energy.wires.WireType;
import pl.pabilo8.immersiveintelligence.api.rotary.IIRotaryUtils;
import pl.pabilo8.immersiveintelligence.api.rotary.belt.MotorBeltType;

/**
 * @author Pabilo8 (pabilo@iiteam.net)
 * @updated 20.07.2026
 * @ii-approved 0.3.1
 * @since 08.08.2024
 */
public class TileEntityWheelSteel extends TileEntityWheelBase
{
	@Override
	public boolean acceptsWireType(WireType category)
	{
		if(!(category instanceof MotorBeltType))
			return false;
		String beltCategory = ((MotorBeltType)category).getBeltCategory();
		return IIRotaryUtils.BELT_CATEGORY.equals(beltCategory)||IIRotaryUtils.TRACK_CATEGORY.equals(beltCategory);
	}

	@Override
	public float getRadius()
	{
		return 8;
	}
}
