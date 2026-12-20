package pl.pabilo8.immersiveintelligence.common.block.rotary_device.tileentity;

import blusunrize.immersiveengineering.api.IEEnums.SideConfig;
import blusunrize.immersiveengineering.api.Lib;
import blusunrize.immersiveengineering.common.Config.IEConfig;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IComparatorOverride;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IConfigurableSides;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IGuiTile;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.ITileDrop;
import blusunrize.immersiveengineering.common.util.ItemNBTHelper;
import blusunrize.immersiveengineering.common.util.Utils;
import blusunrize.immersiveengineering.common.util.inventory.IIEInventory;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ITickable;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.RayTraceResult;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import pl.pabilo8.immersiveintelligence.api.rotary.IIRotaryUtils;
import pl.pabilo8.immersiveintelligence.api.rotary.IMotorGear;
import pl.pabilo8.immersiveintelligence.api.rotary.capability.CapabilityRotaryEnergy;
import pl.pabilo8.immersiveintelligence.api.rotary.capability.RotaryStorage;
import pl.pabilo8.immersiveintelligence.api.rotary.value.RotaryManager;
import pl.pabilo8.immersiveintelligence.api.rotary.value.RotaryPower;
import pl.pabilo8.immersiveintelligence.api.utils.tools.IAdvancedTextOverlay;
import pl.pabilo8.immersiveintelligence.common.IIGUI;
import pl.pabilo8.immersiveintelligence.common.util.RotaryConnections;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT.SyncEvents;
import pl.pabilo8.immersiveintelligence.common.util.tile.TileEntityIIBase;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Device used to split, merge, and regulate the rotary power of many inputs and outputs
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @updated 10.12.2026
 * @ii-approved 0.3.2
 * @since 29.12.2019
 */
public class TileEntityGearbox extends TileEntityIIBase implements ITickable, IAdvancedTextOverlay, IConfigurableSides,
		IComparatorOverride, ITileDrop, IGuiTile, IIEInventory
{
	public static final int GEAR_SLOTS = 3;

	public SideConfig[] sideConfig = {SideConfig.NONE, SideConfig.INPUT, SideConfig.NONE, SideConfig.NONE, SideConfig.NONE, SideConfig.NONE};
	@SyncNBT(name = "rotation", time = 0, events = SyncEvents.TILE_ENERGY_CHANGED)
	public RotaryManager rotary = new RotaryManager(this, new GearboxRotaryStorage(), () -> updateTileForEvent(SyncEvents.TILE_ENERGY_CHANGED));
	public NonNullList<ItemStack> inventory = NonNullList.withSize(GEAR_SLOTS, ItemStack.EMPTY);

	//--- Handling ---//

	@Override
	public void update()
	{
		if(!world.isRemote)
		{
			RotaryPower input = rotary.readInputs();
			rotary.publishOutput(input, rotary.getStorage().transmitRotaryPower(input));
		}
	}

	//--- Capabilities ---//

	@Override
	public boolean hasCapability(@Nonnull Capability<?> capability, @Nullable EnumFacing facing)
	{
		if(capability==CapabilityRotaryEnergy.ROTARY_ENERGY)
		{
			if(facing==null)
				return true;
			if(sideConfig[facing.getIndex()]!=SideConfig.NONE)
				return true;
		}
		return super.hasCapability(capability, facing);
	}

	@Nonnull
	@Override
	public <T> T getCapability(@Nonnull Capability<T> capability, @Nullable EnumFacing facing)
	{
		if(capability==CapabilityRotaryEnergy.ROTARY_ENERGY)
		{
			if(facing==null)
				return (T)rotary.getStorage();
			if(sideConfig[facing.getIndex()]!=SideConfig.NONE)
				return (T)rotary.getStorage();
		}
		return super.getCapability(capability, facing);
	}

	//--- IConfigurableSides ---//

	@Nonnull
	@Override
	public SideConfig getSideConfig(int side)
	{
		return this.sideConfig[side];
	}

	@Override
	public boolean toggleSide(int side, @Nonnull EntityPlayer player)
	{
		sideConfig[side] = SideConfig.next(sideConfig[side]);
		if(!world.isRemote)
			RotaryConnections.invalidate(world);
		this.markDirty();
		this.markContainingBlockForUpdate(null);
		world.addBlockEvent(getPos(), this.getBlockType(), 0, 0);
		return true;
	}

	/**
	 * See {@link Block#eventReceived} for more information. This must return true serverside before it is called
	 * clientside.
	 */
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

	//--- IAdvancedTextOverlay ---//

	@SideOnly(Side.CLIENT)
	@Override
	public String[] getOverlayText(EntityPlayer player, RayTraceResult mop)
	{
		if(Utils.isHammer(player.getHeldItem(EnumHand.MAIN_HAND))&&IEConfig.colourblindSupport)
		{
			SideConfig i = sideConfig[Math.min(sideConfig.length-1, mop.sideHit.ordinal())];
			SideConfig j = sideConfig[Math.min(sideConfig.length-1, mop.sideHit.getOpposite().ordinal())];
			return new String[]{
					I18n.format(Lib.DESC_INFO+"blockSide.facing")
							+": "+I18n.format(Lib.DESC_INFO+"blockSide.connectEnergy."+i),
					I18n.format(Lib.DESC_INFO+"blockSide.opposite")
							+": "+I18n.format(Lib.DESC_INFO+"blockSide.connectEnergy."+j)
			};
		}
		return null;
	}

	//--- IComparatorOverride ---//

	@Override
	public int getComparatorInputOverride()
	{
		//TODO: 19.07.2026 comparator output
		return 0;
	}

	//--- ITileDrop ---//

	@Nonnull
	@Override
	public ItemStack getTileDrop(EntityPlayer player, IBlockState state)
	{
		ItemStack stack = new ItemStack(state.getBlock(), 1, state.getBlock().getMetaFromState(state));
		for(int i = 0; i < 6; i++)
			ItemNBTHelper.setInt(stack, "sideConfig_"+i, sideConfig[i].ordinal());
		return stack;
	}

	@Override
	public void readOnPlacement(EntityLivingBase placer, @Nonnull ItemStack stack)
	{
		for(int i = 0; i < 6; i++)
			if(ItemNBTHelper.hasKey(stack, "sideConfig_"+i))
				sideConfig[i] = SideConfig.values()[ItemNBTHelper.getInt(stack, "sideConfig_"+i)];
	}

	//--- IGuiTile ---//

	@Override
	public boolean canOpenGui()
	{
		return true;
	}

	@Override
	public int getGuiID()
	{
		return IIGUI.GEARBOX.ordinal();
	}

	@Nullable
	@Override
	public TileEntity getGuiMaster()
	{
		return this;
	}

	//--- IIEInventory ---//

	@Override
	public NonNullList<ItemStack> getInventory()
	{
		return inventory;
	}

	@Override
	public boolean isStackValid(int slot, ItemStack stack)
	{
		return stack.getItem() instanceof IMotorGear;
	}

	@Override
	public int getSlotLimit(int slot)
	{
		return 1;
	}

	@Override
	public void doGraphicalUpdates(int slot)
	{

	}

	//--- NBT ---//

	@Override
	public void readCustomNBT(@Nonnull NBTTagCompound nbt, boolean descPacket)
	{
		super.readCustomNBT(nbt, descPacket);
		if(!descPacket&&nbt.hasKey("inventory"))
			inventory = Utils.readInventory(nbt.getTagList("inventory", 10), 3);

		if(nbt.hasKey("sideConfig"))//old NBT style
		{
			int[] old = nbt.getIntArray("sideConfig");
			for(int i = 0; i < old.length; i++)
				sideConfig[i] = SideConfig.values()[old[i]+1];
		}
		else
			for(int i = 0; i < 6; i++)
				sideConfig[i] = SideConfig.values()[nbt.getInteger("sideConfig_"+i)];
	}

	@Override
	public void writeCustomNBT(@Nonnull NBTTagCompound nbt, boolean descPacket)
	{
		super.writeCustomNBT(nbt, descPacket);
		if(!descPacket)
			nbt.setTag("inventory", Utils.writeInventory(inventory));
		for(int i = 0; i < 6; i++)
			nbt.setInteger("sideConfig_"+i, sideConfig[i].ordinal());

	}

	@Override
	public void receiveMessageFromClient(@Nonnull NBTTagCompound message)
	{
		//Keep rotary readings server-side
	}

	//--- Rotary Storage ---//

	public class GearboxRotaryStorage extends RotaryStorage
	{
		private float outputTorque = 0, outputSpeed = 0;

		@Override
		public RotaryPower transmitRotaryPower(RotaryPower input)
		{
			if(world.isBlockPowered(pos)||input==RotaryPower.STOPPED)
				return RotaryPower.STOPPED;
			return input.gear(IIRotaryUtils.getGearTorqueRatio(inventory), 1)
					.slow(IIRotaryUtils.getGearEfficiency(inventory));
		}

		@Override
		public void receiveRotaryPower(@Nullable RotaryPower input, RotaryPower output)
		{
			(input==null?RotaryPower.STOPPED: input).applyTo(this);
			setOutput(output.torque, output.speed);
			rotary.syncIfChanged();
		}

		public void setOutput(float torque, float speed)
		{
			this.outputTorque = torque;
			this.outputSpeed = speed;
		}

		@Override
		public RotationSide getSide(@Nullable EnumFacing facing)
		{
			if(facing==null)
				return RotationSide.NONE;
			return switch(sideConfig[facing.getIndex()])
			{
				case INPUT -> RotationSide.INPUT;
				case OUTPUT -> RotationSide.OUTPUT;
				default -> RotationSide.NONE;
			};
		}

		@Override
		public void deserializeNBT(NBTTagCompound nbt)
		{
			super.deserializeNBT(nbt);
			outputTorque = nbt.getFloat("outputTorque");
			outputSpeed = nbt.getFloat("outputSpeed");
		}

		@Override
		public NBTTagCompound serializeNBT()
		{
			NBTTagCompound nbt = super.serializeNBT();
			nbt.setFloat("outputTorque", outputTorque);
			nbt.setFloat("outputSpeed", outputSpeed);
			return nbt;
		}

		@Override
		public float getOutputTorque()
		{
			return outputTorque;
		}

		@Override
		public float getOutputRotationSpeed()
		{
			return outputSpeed;
		}
	}

}
