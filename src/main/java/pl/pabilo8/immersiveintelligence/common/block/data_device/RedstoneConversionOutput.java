package pl.pabilo8.immersiveintelligence.common.block.data_device;

import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagLongArray;
import net.minecraftforge.common.util.INBTSerializable;
import pl.pabilo8.immersiveintelligence.api.data.DataPacket;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.tileentity.TileEntityRedstoneDataInterface.ConversionSetting;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.EasyNBT;


/**
 * Stores constant levels and times pulses independently for each redstone channel.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 02.12.2026
 */
public final class RedstoneConversionOutput implements INBTSerializable<NBTTagCompound>
{
	private final byte[] levels = new byte[16];
	private final long[] endsAt = new long[16];

	public boolean apply(ConversionSetting rule, DataPacket packet, long tick)
	{
		int channel = rule.getColor().getMetadata();
		byte level = rule.getRedstoneFromData(packet);
		int duration = rule.getOutputStyle().getDuration();
		if(duration!=0&&level==0)
			return false;

		boolean changed = levels[channel]!=level||(endsAt[channel]==0)!=(duration==0);
		levels[channel] = level;
		endsAt[channel] = duration==0?0: tick+duration;
		return changed;
	}

	public boolean expire(long tick)
	{
		boolean changed = false;
		for(int channel = 0; channel < levels.length; channel++)
			if(endsAt[channel]!=0&&tick >= endsAt[channel])
				changed |= clear(channel);
		return changed;
	}

	public boolean clear(int channel)
	{
		boolean changed = levels[channel]!=0;
		levels[channel] = 0;
		endsAt[channel] = 0;
		return changed;
	}

	public int getLevel(int channel)
	{
		return levels[channel];
	}

	public void contribute(byte[] signals)
	{
		for(int i = 0; i < levels.length; i++)
			signals[i] = (byte)Math.max(signals[i], levels[i]);
	}

	@Override
	public NBTTagCompound serializeNBT()
	{
		return EasyNBT.newNBT()
				.withLongArray("times", endsAt)
				.withByteArray("levels", levels)
				.unwrap();
	}

	@Override
	public void deserializeNBT(NBTTagCompound nbt)
	{
		byte[] byteArray = nbt.getByteArray("levels");
		NBTBase times = nbt.getTag("times");
		if(byteArray!=null&&byteArray.length==levels.length)
			System.arraycopy(byteArray, 0, levels, 0, levels.length);
		if(times instanceof NBTTagLongArray longArray)
			System.arraycopy(longArray.data, 0, endsAt, 0, endsAt.length);
	}
}
