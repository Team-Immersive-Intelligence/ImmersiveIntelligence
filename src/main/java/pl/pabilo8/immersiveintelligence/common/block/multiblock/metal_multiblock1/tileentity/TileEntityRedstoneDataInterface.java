package pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.tileentity;

import blusunrize.immersiveengineering.api.TargetingInfo;
import blusunrize.immersiveengineering.api.crafting.IngredientStack;
import blusunrize.immersiveengineering.api.energy.wires.IImmersiveConnectable;
import blusunrize.immersiveengineering.api.energy.wires.ImmersiveNetHandler.Connection;
import blusunrize.immersiveengineering.api.energy.wires.WireType;
import blusunrize.immersiveengineering.api.energy.wires.redstone.IRedstoneConnector;
import blusunrize.immersiveengineering.api.energy.wires.redstone.RedstoneWireNetwork;
import lombok.Getter;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.common.util.INBTSerializable;
import pl.pabilo8.immersiveintelligence.api.data.DataPacket;
import pl.pabilo8.immersiveintelligence.api.data.DataVariable;
import pl.pabilo8.immersiveintelligence.api.data.IIDataHandlingUtils;
import pl.pabilo8.immersiveintelligence.api.data.device.IDataDevice;
import pl.pabilo8.immersiveintelligence.api.data.device.IDataStorageItem;
import pl.pabilo8.immersiveintelligence.api.data.types.*;
import pl.pabilo8.immersiveintelligence.api.data.types.generic.DataType;
import pl.pabilo8.immersiveintelligence.common.IIContent;
import pl.pabilo8.immersiveintelligence.common.IIGUI;
import pl.pabilo8.immersiveintelligence.common.IIUtils;
import pl.pabilo8.immersiveintelligence.common.block.data_device.DataDeviceUtils;
import pl.pabilo8.immersiveintelligence.common.block.data_device.RedstoneConversionOutput;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.multiblock.MultiblockRedstoneInterface;
import pl.pabilo8.immersiveintelligence.common.util.IIReference;
import pl.pabilo8.immersiveintelligence.common.util.ILocalizedEnum;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.EasyCollection;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.EasyNBT;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT.SyncEvents;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.IIMultiblockInterfaces.IIIGuiMultiblockTile;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.TileEntityMultiblockIIConnectable;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.util.MultiblockRedstoneNetwork;

import javax.annotation.Nonnull;
import java.util.Arrays;
import java.util.Collection;
import java.util.Objects;

/**
 * @author Pabilo8 (pabilo@iiteam.net)
 * @updated 03.04.2026
 * @updated 02.12.2026
 * @ii-approved 0.3.1
 * @since 28.06.2019
 */
public class TileEntityRedstoneDataInterface extends TileEntityMultiblockIIConnectable<TileEntityRedstoneDataInterface> implements IDataDevice, IRedstoneConnector, IIIGuiMultiblockTile
{
	@SyncNBT(events = {SyncEvents.TILE_GUI_OPENED, SyncEvents.TILE_RECIPE_CHANGED, SyncEvents.TILE_CLIENT_MESSAGE})
	public EasyCollection<ConversionSetting, NBTTagCompound> dataSettings;
	@SyncNBT(events = {SyncEvents.TILE_GUI_OPENED, SyncEvents.TILE_RECIPE_CHANGED, SyncEvents.TILE_CLIENT_MESSAGE})
	public EasyCollection<ConversionSetting, NBTTagCompound> redstoneSettings;
	@SyncNBT(events = {SyncEvents.TILE_GUI_OPENED, SyncEvents.TILE_RECIPE_CHANGED})
	public NonNullList<ItemStack> inventory;
	@SyncNBT(events = {SyncEvents.TILE_RECIPE_CHANGED})
	public int punchtapeReadProgress = 0;
	@SyncNBT(events = {SyncEvents.TILE_RECIPE_CHANGED})
	public RedstoneConversionOutput redstoneOutput = new RedstoneConversionOutput();

	protected MultiblockRedstoneNetwork<TileEntityRedstoneDataInterface> redstoneNetwork;

	private byte[] recentSignals = new byte[16];
	private boolean refreshSignals = true;
	private boolean refreshNetwork = true;

	public TileEntityRedstoneDataInterface()
	{
		super(MultiblockRedstoneInterface.INSTANCE);
		this.dataSettings = new EasyCollection<>(ConversionSetting::new);
		this.redstoneSettings = new EasyCollection<>(ConversionSetting::new);
		this.inventory = NonNullList.withSize(3, ItemStack.EMPTY);
		this.redstoneNetwork = new MultiblockRedstoneNetwork<>(this);
	}

	@Override
	protected void dummyCleanup()
	{
		this.dataSettings = this.redstoneSettings = null;
		this.inventory = null;
		this.redstoneNetwork = null;
		this.redstoneOutput = null;
		this.recentSignals = null;
	}

	@Override
	public void onChange()
	{
		TileEntityRedstoneDataInterface master = master();
		if(!world.isRemote&&master!=null)
		{
			boolean force = master.refreshSignals;
			master.refreshSignals = false;
			master.reactToRedstoneChange(getNetwork().channelValues, force);
		}
	}

	private ConversionSetting[] outputRules()
	{
		ConversionSetting[] rules = new ConversionSetting[16];
		for(ConversionSetting setting : redstoneSettings)
			rules[setting.getColor().getMetadata()] = setting;
		return rules;
	}

	private void clearChangedOutputs(ConversionSetting[] previous)
	{
		ConversionSetting[] current = outputRules();
		boolean changed = false;
		for(int channel = 0; channel < current.length; channel++)
			if(previous[channel]==null||!previous[channel].matchesRule(current[channel]))
				changed |= redstoneOutput.clear(channel);
		if(changed)
			getNetwork().updateValues();
	}

	@Override
	protected void onUpdate()
	{
		if(!world.isRemote)
			updateRedstone();

		//Progress punchtape reading
		ItemStack punchtapeRedstone = inventory.get(MultiblockRedstoneInterface.SLOT_PUNCHTAPE_REDSTONE);
		ItemStack punchtapeData = inventory.get(MultiblockRedstoneInterface.SLOT_PUNCHTAPE_DATA);

		if(!punchtapeRedstone.isEmpty()||!punchtapeData.isEmpty())
			this.punchtapeReadProgress = Math.min(this.punchtapeReadProgress+1, 100);
		else
			this.punchtapeReadProgress = 0;

		//Check for possibility to output
		if(!world.isRemote&&punchtapeReadProgress >= 100&&inventory.get(MultiblockRedstoneInterface.SLOT_PUNCHTAPE_OUTPUT).isEmpty())
		{
			punchtapeReadProgress = 0;
			//Read and transfer punchtape to output slot
			if(!punchtapeRedstone.isEmpty())
			{
				ConversionSetting[] previous = outputRules();
				inventory.set(MultiblockRedstoneInterface.SLOT_PUNCHTAPE_OUTPUT, processPunchtape(punchtapeRedstone, redstoneSettings));
				inventory.set(MultiblockRedstoneInterface.SLOT_PUNCHTAPE_REDSTONE, ItemStack.EMPTY);
				clearChangedOutputs(previous);
			}
			else if(!punchtapeData.isEmpty())
			{
				inventory.set(MultiblockRedstoneInterface.SLOT_PUNCHTAPE_OUTPUT, processPunchtape(punchtapeData, dataSettings));
				inventory.set(MultiblockRedstoneInterface.SLOT_PUNCHTAPE_DATA, ItemStack.EMPTY);
				refreshSignals = true;
			}
			markDirty();
			updateTileForEvent(SyncEvents.TILE_RECIPE_CHANGED);
		}

	}

	private void updateRedstone()
	{
		boolean changed = redstoneOutput.expire(world.getTotalWorldTime());
		if(refreshNetwork)
		{
			BlockPos mountPos = getBlockPosForPos(multiblock.getPointOfInterest("redstone"));
			if(!world.isBlockLoaded(mountPos))
				return;
			refreshNetwork = false;
			ConversionSetting[] current = outputRules();
			for(int channel = 0; channel < current.length; channel++)
				if(current[channel]==null)
					redstoneOutput.clear(channel);
			RedstoneWireNetwork.updateConnectors(mountPos, world, new RedstoneWireNetwork());
		}
		else if(changed)
			getNetwork().updateValues();

		if(refreshSignals)
		{
			refreshSignals = false;
			reactToRedstoneChange(getNetwork().channelValues, true);
		}
	}

	private ItemStack processPunchtape(ItemStack punchtape, Collection<ConversionSetting> settings)
	{
		//Write
		if(new IngredientStack("punchtapeEmpty").matchesItemStack(punchtape))
		{
			punchtape = IIContent.itemPunchtape.getStack(1);
			DataPacket packet = new DataPacket();
			//Add the settings as new variables
			char c = DataPacket.VARIABLE_NAMES[DataPacket.VARIABLE_NAMES.length-1];
			for(ConversionSetting setting : settings)
				packet.set(c = IIUtils.cycleDataPacketChars(c, true, false), setting.toDataVariable());
			IIContent.itemPunchtape.writeDataToItem(punchtape, packet);
			return punchtape;
		}
		//Read
		assert punchtape.getItem() instanceof IDataStorageItem;
		IDataStorageItem storage = (IDataStorageItem)punchtape.getItem();
		settings.clear();
		//Add the settings
		storage.getStoredData(punchtape).stream()
				.map(DataVariable::getValue)
				.filter(dataType -> dataType instanceof DataTypeMap)
				.map(dataType -> (DataTypeMap)dataType)
				.map(ConversionSetting::new)
				.forEach(settings::add);
		return punchtape;
	}


	@Override
	public boolean isRelay()
	{
		return true;
	}

	@Override
	public void receiveData(DataPacket packet, int pos)
	{
		if(world.isRemote)
			return;
		boolean changed = false;
		long tick = world.getTotalWorldTime();
		for(ConversionSetting setting : redstoneSettings)
			changed |= redstoneOutput.apply(setting, packet, tick);
		if(changed)
		{
			markDirty();
			getNetwork().updateValues();
		}
	}

	@Override
	public RedstoneWireNetwork getNetwork()
	{
		TileEntityRedstoneDataInterface master = master();
		if(master!=null)
			return master.redstoneNetwork.getNetwork();
		return redstoneNetwork==null?new RedstoneWireNetwork(): redstoneNetwork.getNetwork();
	}

	@Override
	public void setNetwork(RedstoneWireNetwork net)
	{
		TileEntityRedstoneDataInterface master = master();
		if(master!=null)
			master.redstoneNetwork.setNetwork(net);
		else if(redstoneNetwork!=null)
			redstoneNetwork.setNetwork(net);
	}

	private void reactToRedstoneChange(byte[] signals, boolean force)
	{
		if(!force&&Arrays.equals(signals, recentSignals))
			return;
		recentSignals = signals.clone();

		DataPacket packet = new DataPacket();
		for(ConversionSetting setting : dataSettings)
		{
			int channel = setting.getColor().getMetadata();
			packet.set(setting.getVariable(), setting.getDataFromRedstone(signals[channel]));
		}
		EnumFacing direction = getDirection("data");
		if(!packet.isEmpty()&&direction!=null)
			sendData(packet, direction.getOpposite(), multiblock.getPointOfInterest("data"));
	}

	@Override
	public World getConnectorWorld()
	{
		return world;
	}

	@Override
	public void updateInput(byte[] signals)
	{
		TileEntityRedstoneDataInterface master = master();
		if(master!=null&&!world.isRemote)
			master.redstoneOutput.contribute(signals);
	}

	@Override
	public void connectCable(WireType type, TargetingInfo target, IImmersiveConnectable other)
	{
		super.connectCable(type, target, other);
		RedstoneWireNetwork.updateConnectors(getPos(), world, new RedstoneWireNetwork());
	}

	@Override
	public void removeCable(Connection connection)
	{
		super.removeCable(connection);
		if(connection!=null&&!world.isRemote&&master()!=null)
			getNetwork().removeFromNetwork(this);
	}

	@Override
	public void onConnectivityUpdate(BlockPos pos, int dimension)
	{
		super.onConnectivityUpdate(pos, dimension);
		TileEntityRedstoneDataInterface master = master();
		if(master!=null)
			master.refreshNetwork = true;
	}

	@Override
	protected boolean isMatchingCable(WireType cableType)
	{
		return Objects.equals(cableType.getCategory(), WireType.REDSTONE_CATEGORY);
	}

	@Override
	public Vec3d getConnectionOffset(Connection con)
	{
		EnumFacing direction = getDirection("data");
		double x = 0.5;
		double z = 0.5;

		if(direction!=null)
		{
			// We just make the assumption, that the data connector is always on the opposite side.
			switch(direction)
			{
				case NORTH:
					x += mirrored?0.125: -0.125;
					break;
				case SOUTH:
					x += mirrored?-0.125: 0.125;
					break;
				case EAST:
					z += mirrored?0.125: -0.125;
					break;
				case WEST:
					z += mirrored?-0.125: 0.125;
					break;
			}
		}
		return new Vec3d(x, 0.75f, z);
	}

	@Override
	@Nonnull
	public NonNullList<ItemStack> getInventory()
	{
		return inventory;
	}

	@Override
	public boolean isStackValid(int slot, ItemStack stack)
	{
		return stack.getItem()==IIContent.itemPunchtape;
	}

	@Override
	public int getSlotLimit(int slot)
	{
		return 1;
	}

	//--- IIIGuiMultiblockTile ---//

	@Override
	public boolean canOpenGui()
	{
		return true;
	}

	@Override
	public IIGUI getGUI()
	{
		return IIGUI.DATA_REDSTONE_INTERFACE_REDSTONE;
	}

	//--- Utils ---//

	public static class ConversionSetting implements INBTSerializable<NBTTagCompound>
	{
		private ConversionMode mode = ConversionMode.BOOLEAN;
		private EnumDyeColor color = EnumDyeColor.WHITE;
		private char variable = 'a';
		private OutputStyle outputStyle = OutputStyle.CONSTANT;

		public ConversionSetting()
		{

		}

		public ConversionSetting(DataTypeMap settings)
		{
			if(settings.size() < 3)
				return;

			//Read string keys by value, including keys restored from a punchtape.
			settings.forEach((key, value) -> {
				if(key instanceof DataTypeString name)
					switch(name.value)
					{
						case "mode" ->
						{
							if(value instanceof DataTypeString text)
								mode = IIUtils.enumValue(ConversionMode.class, text.value);
						}
						case "color" ->
						{
							if(value instanceof DataTypeInteger number)
								color = EnumDyeColor.byMetadata(number.value);
						}
						case "variable" ->
						{
							if(value instanceof DataTypeString text&&text.value.length()==1&&DataPacket.isValidVariable(text.value.charAt(0)))
								variable = text.value.charAt(0);
						}
						case "output_style" ->
						{
							if(value instanceof DataTypeString text)
								outputStyle = IIUtils.enumValue(OutputStyle.class, text.value);
						}
					}
			});
		}

		public DataTypeMap toDataVariable()
		{
			DataTypeMap map = new DataTypeMap();
			map.put("variable", new DataTypeString(String.valueOf(this.variable)));
			map.put("color", new DataTypeInteger(this.color.ordinal()));
			map.put("mode", new DataTypeString(String.valueOf(this.mode)));
			map.put("output_style", new DataTypeString(outputStyle.getName()));
			return map;
		}

		//--- Setters ---//

		public void setMode(ConversionMode mode)
		{
			this.mode = mode;
		}

		public void setColor(EnumDyeColor color)
		{
			this.color = color;
		}

		public void setVariable(char variable)
		{
			this.variable = variable;
		}

		//--- Getters ---//

		public ConversionMode getMode()
		{
			return mode;
		}

		public EnumDyeColor getColor()
		{
			return color;
		}

		public char getVariable()
		{
			return variable;
		}

		public OutputStyle getOutputStyle()
		{
			return outputStyle;
		}

		public void setOutputStyle(OutputStyle outputStyle)
		{
			this.outputStyle = outputStyle;
		}

		public boolean matchesRule(ConversionSetting other)
		{
			return other!=null&&mode==other.mode&&color==other.color&&variable==other.variable&&outputStyle==other.outputStyle;
		}

		//--- Conversion Methods ---//

		/**
		 * Converts a redstone value to a data variable, based on the mode of this setting
		 *
		 * @param value the redstone value to convert
		 * @return a data variable based on the value
		 */
		public DataType getDataFromRedstone(byte value)
		{
			switch(mode)
			{
				case BOOLEAN:
					return new DataTypeBoolean(value > 0);
				case INTEGER_15:
					return new DataTypeInteger(value);
				case INTEGER_255:
					return new DataTypeInteger((int)((float)value/15f*255));
				case INTEGER_100:
					return new DataTypeInteger((int)((float)value/15f*100));
				case FLOAT:
					return new DataTypeFloat((float)value/15f);
				case STRING:
					String s;
					if(value==15)
						s = "on";
					else if(value >= 12)
						s = "high";
					else if(value >= 8)
						s = "med";
					else if(value >= 4)
						s = "low";
					else
						s = "off";
					return new DataTypeString(s);
				default:
					return new DataTypeNull();
			}
		}

		/**
		 * @param packet the packet to read from
		 * @return the redstone value to output, based on the value and the data in the packet
		 */
		public byte getRedstoneFromData(DataPacket packet)
		{
			switch(mode)
			{
				case BOOLEAN:
					return (byte)(IIDataHandlingUtils.asBoolean(variable, packet)?15: 0);
				case INTEGER_15:
					return (byte)MathHelper.clamp(IIDataHandlingUtils.asInt(variable, packet), 0, 15);
				case INTEGER_255:
					return (byte)MathHelper.clamp((float)IIDataHandlingUtils.asInt(variable, packet)/255f*15, 0, 15);
				case INTEGER_100:
					return (byte)MathHelper.clamp((float)IIDataHandlingUtils.asInt(variable, packet)/100f*15, 0, 15);
				case FLOAT:
					return (byte)MathHelper.clamp((int)(IIDataHandlingUtils.asFloat(variable, packet)*15), 0, 15);
				case STRING:
					switch(IIDataHandlingUtils.asString(variable, packet))
					{
						case "on":
							return 15;
						case "off":
							return 0;
						case "low":
							return 4;
						case "high":
							return 12;
						case "med":
							return 8;
						default:
							return 0;
					}
				default:
					return 0;
			}
		}

		//--- NBT ---//

		@Override
		public NBTTagCompound serializeNBT()
		{
			return EasyNBT.newNBT()
					.withEnum("mode", mode)
					.withInt("color", color.ordinal())
					.withChar("variable", variable)
					.withEnum("output_style", outputStyle)
					.unwrap();
		}

		@Override
		public void deserializeNBT(NBTTagCompound nbt)
		{
			EasyNBT enbt = EasyNBT.wrapNBT(nbt);
			this.mode = enbt.getEnum("mode", ConversionMode.class);
			this.color = EnumDyeColor.byMetadata(enbt.getInt("color"));
			this.variable = DataDeviceUtils.readLetter(nbt, "variable");
			this.outputStyle = enbt.getEnum("output_style", OutputStyle.class);
		}
	}

	public enum OutputStyle implements ILocalizedEnum
	{
		CONSTANT(0),
		SHORT_PULSE(1),
		LONG_PULSE(10);

		@Getter
		private final int duration;

		OutputStyle(int duration)
		{
			this.duration = duration;
		}

		@Override
		public String geLocaleKey()
		{
			return IIReference.GUI_LABEL_KEY+"redstone_data_interface.output.";
		}
	}

	public enum ConversionMode implements ILocalizedEnum
	{
		BOOLEAN,
		INTEGER_15,
		INTEGER_255,
		INTEGER_100,
		FLOAT,
		STRING;

		@Override
		public String geLocaleKey()
		{
			return IIReference.GUI_LABEL_KEY+"redstone_data_interface.mode.";
		}
	}
}
