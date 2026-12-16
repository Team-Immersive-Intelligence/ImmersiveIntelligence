package pl.pabilo8.immersiveintelligence.api.rotary.capability;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import pl.pabilo8.immersiveintelligence.api.rotary.value.RotaryPower;
import pl.pabilo8.immersiveintelligence.common.util.RotaryConnections;

import javax.annotation.Nullable;
import java.util.Arrays;

/**
 * Stores rotary speed and torque.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @ii-approved 0.1.0
 * @since 06.01.2020
 */
public class RotaryStorage implements IRotaryEnergy
{
	protected float torque = 0, speed = 0;
	@Nullable
	private OutputFrame[] frames;
	@Nullable
	private RotaryPower[] inputs;
	@Nullable
	private World validatedWorld;
	private long validatedRevision;
	private boolean feedbackBlocked;

	public RotaryStorage()
	{
	}

	public RotaryStorage(float torque, float speed)
	{
		this.torque = torque;
		this.speed = speed;
	}

	//--- Transfer ---//

	public RotaryPower readInputs(World world, BlockPos pos)
	{
		TileEntity receiver = RotaryConnections.getLoadedTile(world, pos);
		if(inputs!=null)
			Arrays.fill(inputs, RotaryPower.STOPPED);
		if(receiver==null||RotaryConnections.isBlocked(world, receiver, this))
			return RotaryPower.STOPPED;

		long tick = world.getTotalWorldTime();
		RotaryPower total = RotaryPower.STOPPED;
		for(EnumFacing side : EnumFacing.VALUES)
			if(RotaryConnections.getPort(receiver, side, false)==this)
			{
				RotaryPower input = RotaryConnections.readInput(world, receiver, side, tick);
				if(inputs==null)
					inputs = new RotaryPower[EnumFacing.VALUES.length];
				inputs[side.ordinal()] = input;
				total = total.merge(input);
			}
		return total;
	}

	public RotaryPower publishOutput(World world, BlockPos pos, RotaryPower available)
	{
		TileEntity source = RotaryConnections.getLoadedTile(world, pos);
		if(source==null)
			return RotaryPower.STOPPED;
		long tick = world.getTotalWorldTime();
		if(RotaryConnections.isBlocked(world, source, this))
			available = RotaryPower.STOPPED;
		if(frames==null)
			frames = new OutputFrame[]{new OutputFrame(), new OutputFrame()};
		OutputFrame frame = frames[(int)(tick&1)];
		if(frame.tick==tick)
			return frame.share;

		Arrays.fill(frame.targets, null);
		int branches = 0, outputs = 0;
		for(EnumFacing side : EnumFacing.VALUES)
			if(RotaryConnections.getPort(source, side, true)==this)
			{
				outputs++;
				Object target = RotaryConnections.getOutputTarget(world, pos, side, this);
				frame.targets[side.ordinal()] = target;
				if(target!=null)
					branches++;
			}
		frame.tick = tick;
		frame.outputs = outputs;
		frame.share = outputs==0?RotaryPower.STOPPED: available.share(Math.max(1, branches));
		return frame.share;
	}

	@Override
	public RotaryPower readPublishedOutput(EnumFacing side, long tick, Object receiver)
	{
		OutputFrame frame = getFrame(tick-1);
		return !feedbackBlocked&&frame!=null&&receiver!=null&&frame.targets[side.ordinal()]==receiver?frame.share: RotaryPower.STOPPED;
	}

	@Override
	public RotaryPower readAvailableOutput(EnumFacing side, long tick)
	{
		OutputFrame frame = getFrame(tick-1);
		return !feedbackBlocked&&frame!=null&&getSide(side).canOutput()?frame.share: RotaryPower.STOPPED;
	}

	@Nullable
	public RotaryPower getPortPower(EnumFacing side, long tick)
	{
		RotationSide role = getSide(side);
		if(role.canInput()&&inputs!=null)
		{
			RotaryPower input = inputs[side.ordinal()];
			return input==null?RotaryPower.STOPPED: input;
		}
		if(!role.canOutput())
			return null;
		OutputFrame frame = getFrame(tick);
		if(frame==null)
			frame = getFrame(tick-1);
		return frame!=null&&(frame.targets[side.ordinal()]!=null||frame.outputs==1)?frame.share: RotaryPower.STOPPED;
	}

	@Nullable
	private OutputFrame getFrame(long tick)
	{
		if(frames==null)
			return null;
		OutputFrame frame = frames[(int)(tick&1)];
		return frame.tick==tick?frame: null;
	}

	//--- Feedback ---//

	public boolean isTopologyCurrent(World world, long revision)
	{
		return validatedWorld==world&&validatedRevision==revision;
	}

	public boolean isFeedbackBlocked()
	{
		return feedbackBlocked;
	}

	public void setFeedback(World world, long revision, boolean blocked)
	{
		if(feedbackBlocked!=blocked)
			frames = null;
		validatedWorld = world;
		validatedRevision = revision;
		feedbackBlocked = blocked;
	}

	//--- NBT ---//

	@Override
	public void deserializeNBT(NBTTagCompound nbt)
	{
		IRotaryEnergy.super.deserializeNBT(nbt);
		frames = null;
		inputs = null;
		validatedWorld = null;
		feedbackBlocked = false;
	}

	//--- IRotaryEnergy ---//

	@Override
	public float getTorque()
	{
		return this.torque;
	}

	@Override
	public void setTorque(float torque)
	{
		this.torque = torque;
	}

	@Override
	public float getRotationSpeed()
	{
		return this.speed;
	}

	@Override
	public void setRotationSpeed(float speed)
	{
		this.speed = speed;
	}

	@Override
	public RotationSide getSide(@Nullable EnumFacing facing)
	{
		return RotationSide.NONE;
	}

	private static final class OutputFrame
	{
		final Object[] targets = new Object[EnumFacing.VALUES.length];
		long tick = Long.MIN_VALUE;
		RotaryPower share = RotaryPower.STOPPED;
		int outputs;
	}
}
