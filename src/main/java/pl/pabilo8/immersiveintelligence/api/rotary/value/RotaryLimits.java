package pl.pabilo8.immersiveintelligence.api.rotary.value;

import lombok.Value;
import pl.pabilo8.immersiveintelligence.api.rotary.IIRotaryUtils;
import pl.pabilo8.immersiveintelligence.api.rotary.capability.IRotaryEnergy;
import pl.pabilo8.immersiveintelligence.common.util.IIMath;

/**
 * Defines the rotary operating range of a machine.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 08.12.2026
 */
@Value
public class RotaryLimits
{
	public int speedMin, speedEfficient, speedMax;
	public int torqueMin, torqueEfficient, torqueMax;

	public RotaryLimits(int speedMin, int speedEfficient, int speedMax, int torqueMin, int torqueEfficient, int torqueMax)
	{
		this.speedMax = Math.max(1, speedMax);
		this.speedMin = IIMath.clamp(speedMin, 0, this.speedMax);
		this.speedEfficient = IIMath.clamp(speedEfficient, Math.max(1, this.speedMin), this.speedMax);
		this.torqueMax = Math.max(1, torqueMax);
		this.torqueMin = IIMath.clamp(torqueMin, 0, this.torqueMax);
		this.torqueEfficient = IIMath.clamp(torqueEfficient, Math.max(1, this.torqueMin), this.torqueMax);
	}

	//--- Operating Range ---//

	public boolean isOverloaded(IRotaryEnergy input)
	{
		return input.getRotationSpeed() > speedMax||input.getTorque() > torqueMax;
	}

	public float workRate(IRotaryEnergy input)
	{
		return isOverloaded(input)?0: IIRotaryUtils.getEffectiveEnergy(input, speedMin, speedEfficient, torqueMin, torqueEfficient);
	}

	//--- Array Conversion ---//

	public boolean matches(int[] values)
	{
		return values.length==6&&values[0]==speedMin&&values[1]==speedEfficient&&values[2]==speedMax
				&&values[3]==torqueMin&&values[4]==torqueEfficient&&values[5]==torqueMax;
	}

	public int[] toArray()
	{
		return new int[]{speedMin, speedEfficient, speedMax, torqueMin, torqueEfficient, torqueMax};
	}

	public static RotaryLimits fromArray(int[] values)
	{
		return new RotaryLimits(values[0], values[1], values[2], values[3], values[4], values[5]);
	}
}
