package pl.pabilo8.immersiveintelligence.api.rotary.value;

import lombok.Getter;
import lombok.Setter;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.common.util.INBTSerializable;
import pl.pabilo8.immersiveintelligence.api.rotary.capability.RotaryStorage;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Machines;
import pl.pabilo8.immersiveintelligence.common.network.IIPacketHandler;
import pl.pabilo8.immersiveintelligence.common.network.messages.MessageParticleEffect;

import javax.annotation.Nullable;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Stores and synchronises a machine's rotary readings and monitors input overloads.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 09.12.2026
 */
public class RotaryManager implements INBTSerializable<NBTTagCompound>
{
	@Getter
	private final RotaryStorage storage;
	@Setter
	private Vec3d sparkPosition;
	private final TileEntity machine;
	private final Supplier<RotaryLimits> limits;
	private final Supplier<BlockPos> portPosition;
	private final Supplier<EnumFacing> inputSide;
	private final Runnable sync;
	@Nullable
	private RotaryLimits syncedLimits;
	private RotaryPower lastSyncedInput, lastSyncedOutput;
	private boolean hasInput, failed;
	private int overloadTicks;

	public RotaryManager(TileEntity machine, RotaryStorage storage, Runnable sync)
	{
		this.machine = machine;
		this.storage = storage;
		this.sync = sync;
		this.limits = () -> null;
		this.portPosition = machine::getPos;
		this.inputSide = () -> null;
	}

	public RotaryManager(TileEntity machine, Supplier<BlockPos> portPosition, Supplier<EnumFacing> inputSide, Supplier<RotaryLimits> limits, Runnable sync)
	{
		this.machine = machine;
		this.limits = limits;
		this.portPosition = portPosition;
		this.inputSide = inputSide;
		this.sync = sync;
		this.storage = new RotaryStorage()
		{
			@Override
			public RotationSide getSide(@Nullable EnumFacing side)
			{
				return side!=null&&side==inputSide.get()?RotationSide.INPUT: RotationSide.NONE;
			}

			@Override
			public RotaryLimits getLimits()
			{
				return RotaryManager.this.getLimits();
			}

			@Override
			public void receiveRotaryPower(@Nullable RotaryPower input, RotaryPower output)
			{
				setPower(input==null?RotaryPower.STOPPED: input);
			}
		};
	}

	//--- Handling ---//

	/**
	 * Samples the rotary input port and checks for overload.
	 *
	 * @return true while an overload blocks work
	 */
	public boolean update()
	{
		if(!machine.hasWorld()||machine.getWorld().isRemote)
			return false;

		//Read from the preceding tick before doing work
		World world = machine.getWorld();
		BlockPos port = portPosition.get();
		RotaryPower input = storage.readInputs(world, port);
		if(hasInput||input!=RotaryPower.STOPPED||getPower()!=RotaryPower.STOPPED)
			setPower(input);

		RotaryLimits ratings = getLimits();
		//Reset the overload timer
		if(!hasInput||ratings==null||!ratings.isOverloaded(storage))
		{
			overloadTicks = 0;
			failed = false;
			return false;
		}

		//Emit sparks
		if(world.getTotalWorldTime()%2==0)
			emitSpark(world, sparkPosition!=null?sparkPosition: getSparkPosition(port, inputSide.get()));
		//Break the input port after sustained overload
		if(!failed&&++overloadTicks >= Machines.rotaryMachineOverloadTicks)
		{
			failed = true;
			world.createExplosion(null, port.getX(), port.getY(), port.getZ(), 4, true);
		}
		return true;
	}

	private Vec3d getSparkPosition(BlockPos port, @Nullable EnumFacing side)
	{
		double x = side==null?0: side.getFrontOffsetX()*0.5;
		double z = side==null?0: side.getFrontOffsetZ()*0.5;
		return new Vec3d(port).addVector(0.5+x, side==EnumFacing.DOWN?0: 1, 0.5+z);
	}

	protected void emitSpark(World world, Vec3d position)
	{
		float yaw = world.rand.nextFloat()*(float)(2*Math.PI);
		IIPacketHandler.sendToClient(new MessageParticleEffect("debris/rotary_spark", world, position, Vec3d.ZERO,
				yaw, -(float)Math.PI/4, null));
	}

	//--- Readings ---//

	public RotaryPower readInputs()
	{
		return storage.readInputs(machine.getWorld(), portPosition.get());
	}

	public void publishOutput(RotaryPower input, RotaryPower output)
	{
		RotaryPower share = storage.publishOutput(machine.getWorld(), portPosition.get(), output);
		storage.receiveRotaryPower(input, share);
	}

	public RotaryPower getPower()
	{
		return RotaryPower.input(storage);
	}

	public void setPower(RotaryPower power)
	{
		hasInput = true;
		RotaryLimits ratings = getLimits();
		boolean overloaded = ratings!=null&&ratings.isOverloaded(storage);
		power.applyTo(storage);
		syncIfChanged(ratings, overloaded!=(ratings!=null&&ratings.isOverloaded(storage)));
	}

	public boolean hasInput()
	{
		return hasInput;
	}

	@Nullable
	public RotaryLimits getLimits()
	{
		return machine.hasWorld()&&machine.getWorld().isRemote&&syncedLimits!=null?syncedLimits: limits.get();
	}

	public float getWorkRate()
	{
		RotaryLimits ratings = getLimits();
		return ratings!=null&&(hasInput||machine.hasWorld()&&machine.getWorld().isRemote)?ratings.workRate(storage): 0;
	}

	//--- Synchronisation ---//

	public void syncIfChanged()
	{
		syncIfChanged(getLimits(), false);
	}

	private void syncIfChanged(@Nullable RotaryLimits ratings, boolean force)
	{
		if(!machine.hasWorld()||machine.getWorld().isRemote)
			return;
		RotaryPower input = getPower(), output = RotaryPower.output(storage);
		if(force||!Objects.equals(ratings, syncedLimits)
				||shouldSync(input, lastSyncedInput)||shouldSync(output, lastSyncedOutput))
		{
			syncedLimits = ratings;
			lastSyncedInput = input;
			lastSyncedOutput = output;
			sync.run();
		}
	}

	private boolean shouldSync(RotaryPower power, @Nullable RotaryPower previous)
	{
		return previous==null||!power.equals(previous)&&(power==RotaryPower.STOPPED||machine.getWorld().getTotalWorldTime()%5==0);
	}

	//--- NBT ---//

	@Override
	public NBTTagCompound serializeNBT()
	{
		NBTTagCompound nbt = storage.serializeNBT();
		RotaryLimits ratings = getLimits();
		if(ratings!=null)
			nbt.setIntArray("ratings", ratings.toArray());
		return nbt;
	}

	@Override
	public void deserializeNBT(NBTTagCompound nbt)
	{
		storage.deserializeNBT(nbt);
		int[] ratings = nbt.getIntArray("ratings");
		if(ratings.length==6)
			syncedLimits = RotaryLimits.fromArray(ratings);
	}

}
