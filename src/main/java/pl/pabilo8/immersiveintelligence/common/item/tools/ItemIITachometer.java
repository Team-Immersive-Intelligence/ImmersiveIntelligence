package pl.pabilo8.immersiveintelligence.common.item.tools;

import blusunrize.immersiveengineering.api.tool.ITool;
import blusunrize.immersiveengineering.common.util.ChatUtils;
import com.google.common.collect.ImmutableSet;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import pl.pabilo8.immersiveintelligence.api.rotary.IRotaryConnector;
import pl.pabilo8.immersiveintelligence.api.rotary.IRotaryConnector.BeltStatus;
import pl.pabilo8.immersiveintelligence.api.rotary.capability.CapabilityRotaryEnergy;
import pl.pabilo8.immersiveintelligence.api.rotary.capability.IRotaryEnergy;
import pl.pabilo8.immersiveintelligence.api.rotary.value.RotaryLimits;
import pl.pabilo8.immersiveintelligence.api.rotary.value.RotaryPower;
import pl.pabilo8.immersiveintelligence.common.util.IIReference;
import pl.pabilo8.immersiveintelligence.common.util.IIStringUtil;
import pl.pabilo8.immersiveintelligence.common.util.RotaryConnections;
import pl.pabilo8.immersiveintelligence.common.util.item.IICategory;
import pl.pabilo8.immersiveintelligence.common.util.item.IIItemEnum.IIItemProperties;
import pl.pabilo8.immersiveintelligence.common.util.item.ItemIIBase;
import pl.pabilo8.modworks.annotations.item.GeneratedItemModels;
import pl.pabilo8.modworks.annotations.item.ItemModelType;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 30.05.2019
 */
@GeneratedItemModels(itemName = "tachometer", type = ItemModelType.ITEM_SIMPLE_TOOL, texturePath = "tools/tachometer_tool")
@IIItemProperties(category = IICategory.TOOLS)
public class ItemIITachometer extends ItemIIBase implements ITool
{

	public ItemIITachometer()
	{
		super("tachometer", 1);
		canRepair = false;
	}

	//--- Item Use ---//

	/**
	 * allows items to add custom lines of information to the mouseover description
	 */
	@Override
	public void addInformation(@Nonnull ItemStack stack, @Nullable World world, List<String> list, @Nonnull ITooltipFlag flag)
	{
		list.add(IIStringUtil.getItalicString(I18n.format(IIReference.DESCRIPTION_KEY+"tachometer")));
	}

	@Nonnull
	@Override
	public EnumActionResult onItemUse(@Nonnull EntityPlayer player, World worldIn, @Nonnull BlockPos pos, @Nonnull EnumHand hand, @Nonnull EnumFacing facing, float hitX, float hitY, float hitZ)
	{
		if(worldIn.isRemote)
			return EnumActionResult.PASS;

		TileEntity tile = worldIn.getTileEntity(pos);
		IRotaryEnergy energy = getReading(tile, facing);
		if(energy==null)
			return EnumActionResult.PASS;

		String key = IIReference.GUI_TOOLTIP_KEY;
		List<ITextComponent> lines = new ArrayList<>();
		float torque = energy.getTorque(), outputTorque = energy.getOutputTorque();
		float speed = energy.getRotationSpeed(), outputSpeed = energy.getOutputRotationSpeed();
		IRotaryEnergy.RotationSide role = energy.getSide(facing);
		RotaryPower port = RotaryConnections.getPortPower(worldIn, pos, facing);
		if(role==IRotaryEnergy.RotationSide.OUTPUT)
			lines.add(new TextComponentTranslation(key+"rotary.output", display(port==null?outputSpeed: port.speed),
					display(port==null?outputTorque: port.torque)));
		else if(role==IRotaryEnergy.RotationSide.INPUT&&port!=null)
			lines.add(new TextComponentTranslation(key+"mech_torque.message.basic", display(port.speed), display(port.torque)));
		else if(torque!=outputTorque||speed!=outputSpeed)
			lines.add(new TextComponentTranslation(key+"mech_torque.message.advanced",
					display(speed), display(torque), display(outputSpeed), display(outputTorque)));
		else
			lines.add(new TextComponentTranslation(key+"mech_torque.message.basic", display(speed), display(torque)));

		RotaryLimits limits = energy.getLimits();
		if(limits!=null)
		{
			lines.add(new TextComponentTranslation(key+"rotary.range", limits.speedMin, limits.speedEfficient, limits.torqueMin, limits.torqueEfficient));
			if(limits.isOverloaded(energy))
				lines.add(new TextComponentTranslation(key+"rotary.overloaded"));
			else if(limits.workRate(energy)==0)
				lines.add(new TextComponentTranslation(key+"rotary.below_minimum"));
		}
		if(tile instanceof IRotaryConnector)
		{
			BeltStatus status = ((IRotaryConnector)tile).getBeltStatus();
			if(status!=BeltStatus.NORMAL)
				lines.add(new TextComponentTranslation(key+"rotary.belt."+status.name().toLowerCase(Locale.ROOT)));
		}
		ChatUtils.sendServerNoSpamMessages(player, lines.toArray(new ITextComponent[0]));
		return EnumActionResult.SUCCESS;
	}

	//--- Readings ---//

	@Nullable
	public static IRotaryEnergy getReading(@Nullable TileEntity tile, EnumFacing side)
	{
		if(tile==null)
			return null;
		return tile.getCapability(CapabilityRotaryEnergy.ROTARY_ENERGY, tile instanceof IRotaryConnector?null: side);
	}

	private static String display(float value)
	{
		return String.format(Locale.ROOT, "%.2f", value);
	}

	//--- ITool ---//

	@Nonnull
	@Override
	public Set<String> getToolClasses(@Nonnull ItemStack stack)
	{
		return ImmutableSet.of(IIReference.TOOL_TACHOMETER);
	}

	@Override
	public boolean isTool(ItemStack item)
	{
		return true;
	}
}
