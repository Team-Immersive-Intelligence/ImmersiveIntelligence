package pl.pabilo8.immersiveintelligence.common.compat;

import blusunrize.immersiveengineering.common.Config.IEConfig.Machines;
import mysticalmechanics.api.IMechCapability;
import mysticalmechanics.tileentity.TileEntityAxle;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import pl.pabilo8.immersiveintelligence.ImmersiveIntelligence;
import pl.pabilo8.immersiveintelligence.api.rotary.IIRotaryUtils;
import pl.pabilo8.immersiveintelligence.api.rotary.value.RotaryPower;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.MechanicalDevices;
import pl.pabilo8.immersiveintelligence.common.block.rotary_device.tileentity.TileEntityTransmissionBox;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import static mysticalmechanics.api.MysticalMechanicsAPI.MECH_CAPABILITY;
import static pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.MechanicalDevices.rofConversionRatio;

/**
 * @author GabrielV (gabriel@iiteam.net)
 * @since 21.04.2024
 */
public class MysticalMechanicsAPIHelper extends IICompatModule
{
	public static final ResourceLocation CAPABILITY_RES = new ResourceLocation(ImmersiveIntelligence.MODID, "mm_transmision");

	//--- IICompatModule ---//

	@Override
	public String getName()
	{
		return "mysticalmechanics";
	}

	@Override
	public void preInit()
	{
	}

	@Override
	public void init()
	{
		MinecraftForge.EVENT_BUS.register(this);
	}

	@Override
	public void postInit()
	{
		IIRotaryUtils.TORQUE_BLOCKS.put(tileEntity -> tileEntity instanceof TileEntityAxle,
				rotation -> MechanicalDevices.dynamoMMAxleTorque);
		IIRotaryUtils.TORQUE_TILES.put(this::hasMechanicalPort, (box, tile) -> {
			EnumFacing side = box.getFacing().getOpposite();
			IMechCapability source = tile.hasCapability(MECH_CAPABILITY, side)?tile.getCapability(MECH_CAPABILITY, side): null;
			if(source!=null&&source.isOutput(side)&&rofConversionRatio > 0)
			{
				double watts = source.getPower(side)*Machines.dynamo_output;
				float torque = MechanicalDevices.dynamoMMAxleTorque;
				box.sampleExternalPower(RotaryPower.of(watts/torque, torque));
			}
		});
	}

	@Override
	public void registerRecipes()
	{
	}

	//--- Mechanical Power ---//

	@SubscribeEvent
	public void onAttachCapabilities(AttachCapabilitiesEvent<TileEntity> event)
	{
		if(event.getObject() instanceof TileEntityTransmissionBox)
			if(!event.getCapabilities().containsKey(CAPABILITY_RES))
				event.addCapability(CAPABILITY_RES, new MMTransmissionBoxHandler((TileEntityTransmissionBox)event.getObject()));
	}

	private boolean hasMechanicalPort(TileEntity tile)
	{
		if(tile!=null)
			for(EnumFacing face : EnumFacing.values())
				if(tile.hasCapability(MECH_CAPABILITY, face))
					return true;
		return false;
	}

	private static class MMTransmissionBoxHandler implements IMechCapability, ICapabilityProvider
	{
		TileEntityTransmissionBox box;
		double power = 0.0;

		MMTransmissionBoxHandler(TileEntityTransmissionBox box)
		{
			this.box = box;
		}

		@Override
		public boolean isOutput(EnumFacing from)
		{
			return false;
		}

		@Override
		public boolean isInput(EnumFacing from)
		{
			return from==box.getFacing();
		}

		@Override
		public boolean hasCapability(@Nonnull Capability<?> capability, @Nullable EnumFacing enumFacing)
		{
			return capability==MECH_CAPABILITY;
		}

		@Nullable
		@Override
		public <T> T getCapability(@Nonnull Capability<T> capability, @Nonnull EnumFacing enumFacing)
		{
			return capability==MECH_CAPABILITY?(T)this: null;
		}

		@Override
		public double getPower(EnumFacing enumFacing)
		{
			return this.power;
		}

		@Override
		public void setPower(double power, EnumFacing side)
		{
			if(isInput(side))
				this.power = power;
		}

		public void readFromNBT(NBTTagCompound tag)
		{
			this.power = tag.getDouble("mech_power");
		}

		public void writeToNBT(NBTTagCompound tag)
		{
			tag.setDouble("mech_power", this.power);
		}

		@Override
		public void onPowerChange()
		{
		}
	}


}
