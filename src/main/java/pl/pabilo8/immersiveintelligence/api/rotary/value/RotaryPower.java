package pl.pabilo8.immersiveintelligence.api.rotary.value;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Value;
import pl.pabilo8.immersiveintelligence.api.rotary.capability.IRotaryEnergy;
import pl.pabilo8.immersiveintelligence.common.util.IIMath;

/**
 * Represents finite rotary speed and torque.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 08.12.2026
 */
@Value
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class RotaryPower
{
	public static final RotaryPower STOPPED = new RotaryPower(0, 0);
	public float speed, torque;

	//--- Constructor Methods ---//

	public static RotaryPower of(double speed, double torque)
	{
		float s = (float)speed, t = (float)torque;
		return Float.isFinite(s)&&Float.isFinite(t)&&s > 0&&t > 0?new RotaryPower(s, t): STOPPED;
	}

	public static RotaryPower input(IRotaryEnergy energy)
	{
		return of(energy.getRotationSpeed(), energy.getTorque());
	}

	public static RotaryPower output(IRotaryEnergy energy)
	{
		return of(energy.getOutputRotationSpeed(), energy.getOutputTorque());
	}

	//--- Transfer ---//

	public RotaryPower merge(RotaryPower other)
	{
		if(this==STOPPED)
			return other;
		if(other==STOPPED)
			return this;
		return of(Math.min(speed, other.speed), (double)torque+other.torque);
	}

	public RotaryPower share(int count)
	{
		return count==1?this: of(speed, torque/(double)count);
	}

	public RotaryPower gear(double torqueRatio, double efficiency)
	{
		return of(speed/torqueRatio, torque*torqueRatio*Math.min(1, efficiency));
	}

	public RotaryPower slow(double fraction)
	{
		return of(speed*IIMath.clamp(fraction, 0, 1), torque);
	}

	public RotaryPower attenuate(double fraction)
	{
		return of(speed, torque*IIMath.clamp(fraction, 0, 1));
	}

	public boolean applyTo(IRotaryEnergy storage)
	{
		if(storage.getRotationSpeed()==speed&&storage.getTorque()==torque)
			return false;
		storage.setRotationSpeed(speed);
		storage.setTorque(torque);
		return true;
	}
}
