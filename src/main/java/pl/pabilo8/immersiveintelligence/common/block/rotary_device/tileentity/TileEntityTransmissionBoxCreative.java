package pl.pabilo8.immersiveintelligence.common.block.rotary_device.tileentity;

import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IComparatorOverride;
import blusunrize.immersiveengineering.common.blocks.TileEntityIEBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraftforge.common.capabilities.Capability;
import pl.pabilo8.immersiveintelligence.api.rotary.capability.CapabilityRotaryEnergy;
import pl.pabilo8.immersiveintelligence.api.rotary.capability.RotaryStorage;
import pl.pabilo8.immersiveintelligence.api.rotary.value.RotaryPower;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

public class TileEntityTransmissionBoxCreative extends TileEntityIEBase implements IComparatorOverride, ITickable
{
	public int comparatorOutput = 0;
	private RotaryPower allocated = RotaryPower.STOPPED;
	RotaryStorage rotation = new RotaryStorage(0, 0)
	{
		@Override
		public float getRotationSpeed()
		{
			return world.isBlockPowered(pos)?512: 80;
		}

		@Override
		public float getTorque()
		{
			return world.isBlockPowered(pos)?150: 25;
		}

		@Override
		public float getOutputTorque()
		{
			return world.isRemote?getTorque(): allocated.torque;
		}

		@Override
		public float getOutputRotationSpeed()
		{
			return world.isRemote?getRotationSpeed(): allocated.speed;
		}

		@Override
		public RotationSide getSide(@Nullable EnumFacing facing)
		{
			return RotationSide.OUTPUT;
		}

		@Override
		public RotaryPower transmitRotaryPower(RotaryPower input)
		{
			return RotaryPower.input(this);
		}

		@Override
		public void receiveRotaryPower(@Nullable RotaryPower input, RotaryPower output)
		{
			allocated = output;
		}
	};

	//--- Handling ---//

	@Override
	public void update()
	{
		if(!world.isRemote)
			allocated = rotation.publishOutput(world, pos, RotaryPower.input(rotation));
	}

	//--- Capabilities ---//

	@Override
	public boolean hasCapability(@Nonnull Capability<?> capability, @Nullable EnumFacing facing)
	{
		if(capability==CapabilityRotaryEnergy.ROTARY_ENERGY)
			return true;
		return super.hasCapability(capability, facing);
	}

	@Nonnull
	@Override
	public <T> T getCapability(@Nonnull Capability<T> capability, @Nullable EnumFacing facing)
	{
		if(capability==CapabilityRotaryEnergy.ROTARY_ENERGY)
			return (T)rotation;
		return super.getCapability(capability, facing);
	}

	//--- IComparatorOverride ---//

	@Override
	public int getComparatorInputOverride()
	{
		return this.comparatorOutput;
	}

	@Override
	public boolean receiveClientEvent(int id, int arg)
	{
		if(id==0)
		{
			this.markContainingBlockForUpdate(null);
			return true;
		}
		return false;
	}

	//--- NBT ---//

	@Override
	public void readCustomNBT(@Nonnull NBTTagCompound nbt, boolean descPacket)
	{

	}

	@Override
	public void writeCustomNBT(@Nonnull NBTTagCompound nbt, boolean descPacket)
	{

	}

}
