package pl.pabilo8.immersiveintelligence.api.rotary.capability;

import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.Capability.IStorage;
import net.minecraftforge.common.capabilities.CapabilityInject;
import net.minecraftforge.common.capabilities.CapabilityManager;
import pl.pabilo8.immersiveintelligence.api.rotary.value.RotaryPower;

/**
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 05.01.2020
 */
public class CapabilityRotaryEnergy
{
	@CapabilityInject(IRotaryEnergy.class)
	public static Capability<IRotaryEnergy> ROTARY_ENERGY = null;

	//--- Registration ---//

	public static void register()
	{
		CapabilityManager.INSTANCE.register(IRotaryEnergy.class, new IStorage<IRotaryEnergy>()
				{
					@Override
					public NBTBase writeNBT(Capability<IRotaryEnergy> capability, IRotaryEnergy instance, EnumFacing side)
					{
						NBTTagCompound tag = new NBTTagCompound();
						tag.setFloat("rpm", instance.getRotationSpeed());
						tag.setFloat("torque", instance.getTorque());
						return tag;
					}

					@Override
					public void readNBT(Capability<IRotaryEnergy> capability, IRotaryEnergy instance, EnumFacing side, NBTBase nbt)
					{
						if(!(instance instanceof RotaryStorage))
							throw new IllegalArgumentException("Can not deserialize to an INSTANCE that isn't the default implementation");
						if(nbt instanceof NBTTagCompound)
						{
							NBTTagCompound tag = (NBTTagCompound)nbt;
							RotaryPower.of(tag.getFloat("rpm"), tag.getFloat("torque")).applyTo(instance);
						}
					}
				},
				RotaryStorage::new);
	}
}
