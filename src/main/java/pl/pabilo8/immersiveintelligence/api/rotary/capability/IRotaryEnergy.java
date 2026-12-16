package pl.pabilo8.immersiveintelligence.api.rotary.capability;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.util.INBTSerializable;
import pl.pabilo8.immersiveintelligence.api.rotary.value.RotaryLimits;
import pl.pabilo8.immersiveintelligence.api.rotary.value.RotaryPower;

import pl.pabilo8.immersiveintelligence.common.util.IIMath;

import javax.annotation.Nullable;

/**
 * Exposes rotary speed in D/t and torque in IT.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @ii-approved 0.3.1
 * @updated 10.10.2025
 * @since 06.01.2020
 */
public interface IRotaryEnergy extends INBTSerializable<NBTTagCompound>
{

	//--- Readings ---//

	/**
	 * @return Torque in IT
	 */
	float getTorque();

	/**
	 * @param torque in IT
	 */
	void setTorque(float torque);

	/**
	 * @return Degrees per tick
	 */
	float getRotationSpeed();

	/**
	 * Sets degrees per tick value
	 *
	 * @param speed degrees per tick
	 */
	void setRotationSpeed(float speed);

	/**
	 * Returns the output of a device with separate input and output readings.
	 *
	 * @return output torque in IT
	 */
	default float getOutputTorque()
	{
		return getTorque();
	}

	/**
	 * Returns the output of a device with separate input and output readings.
	 *
	 * @return output speed
	 */
	default float getOutputRotationSpeed()
	{
		return getRotationSpeed();
	}

	/**
	 * Energy in Immersive Flux / Tick (1 IF/tick = 0.00134 MHp = 0.25 EU/tick = 0.36 RU)
	 * In Gregtech: 1 RU -> 0.6875 EU, the conversion RoF to IF to EU to RU gives result of 0.36,
	 *
	 * @return the amount of energy in RoF
	 */
	default float getEnergy()
	{
		return getTorque()*getRotationSpeed();
	}

	//--- Ports ---//

	/**
	 * @param facing the queried face, or null for an unsided query
	 * @return side type
	 */
	RotationSide getSide(@Nullable EnumFacing facing);

	@Nullable
	default RotaryLimits getLimits()
	{
		return null;
	}

	//--- Transfer ---//

	/**
	 * Reads the share published for a receiver on the preceding tick.
	 */
	default RotaryPower readPublishedOutput(EnumFacing side, long tick, Object receiver)
	{
		return RotaryPower.STOPPED;
	}

	/**
	 * Reads the preceding tick's available output for an unbelted connector.
	 */
	default RotaryPower readAvailableOutput(EnumFacing side, long tick)
	{
		return RotaryPower.STOPPED;
	}

	/**
	 * Computes output from the merged input for this tick.
	 *
	 * @param input merged input, or stopped power if no input is running
	 * @return power available before splitting it between connected outputs
	 */
	default RotaryPower transmitRotaryPower(RotaryPower input)
	{
		return RotaryPower.output(this);
	}

	/**
	 * Receives the resolved input and output.
	 *
	 * @param input  merged input, or null when the device has no input face
	 * @param output power allocated to each connected output
	 */
	default void receiveRotaryPower(@Nullable RotaryPower input, RotaryPower output)
	{
		if(input!=null)
			input.applyTo(this);
	}

	//--- Smoothing ---//

	/**
	 * @param other  rotational energy storage
	 * @param facing of the other storage being accessed
	 * @return whether the D/t/torque has changed
	 */
	default boolean handleRotation(IRotaryEnergy other, EnumFacing facing)
	{
		if(other!=null&&other.getSide(facing).canOutput)
			return grow(other, 0.01f);
		return false;
	}

	/**
	 * Moves the stored values towards the input.
	 *
	 * @param other   rotary device's energy storage
	 * @param percent step multiplier
	 */
	default boolean grow(IRotaryEnergy other, float percent)
	{
		return grow(other.getOutputRotationSpeed(), other.getOutputTorque(), percent);
	}

	default boolean grow(float other_speed, float other_torque, float percent)
	{
		float torque = getTorque(), speed = getRotationSpeed();
		setTorque(approach(torque, other_torque, percent));
		setRotationSpeed(approach(speed, other_speed, percent));
		return getTorque()!=torque||getRotationSpeed()!=speed;
	}

	static float approach(float value, float target, float percent)
	{
		if(!Float.isFinite(value)||value < 0)
			value = 0;
		if(!Float.isFinite(target)||target < 0)
			target = 0;
		float rate = Float.isFinite(percent)?IIMath.clamp(percent, 0, 1): 0;
		float step = Math.max(Math.max(value, target)*rate, 0.1f);
		return IIMath.progressValue(value, target, step, 1);
	}

	//--- NBT ---//

	@Override
	default NBTTagCompound serializeNBT()
	{
		NBTTagCompound nbt = new NBTTagCompound();
		nbt.setFloat("speed", getRotationSpeed());
		nbt.setFloat("torque", getTorque());
		return nbt;
	}

	@Override
	default void deserializeNBT(NBTTagCompound nbt)
	{
		RotaryPower.of(nbt.getFloat("speed"), nbt.getFloat("torque")).applyTo(this);
	}

	//--- Port Roles ---//

	enum RotationSide
	{
		INPUT(true, false),
		OUTPUT(false, true),
		BOTH(true, true),
		NONE(false, false);

		private final boolean canInput;

		private final boolean canOutput;

		RotationSide(boolean canInput, boolean canOutput)
		{
			this.canInput = canInput;
			this.canOutput = canOutput;
		}

		public boolean canInput()
		{
			return canInput;
		}

		public boolean canOutput()
		{
			return canOutput;
		}
	}
}
