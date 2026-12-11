package pl.pabilo8.immersiveintelligence.common.wire;

import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import pl.pabilo8.immersiveintelligence.api.rotary.IIRotaryUtils;
import pl.pabilo8.immersiveintelligence.api.rotary.belt.MotorBeltType;
import pl.pabilo8.immersiveintelligence.common.IIContent;
import pl.pabilo8.immersiveintelligence.common.IISounds;
import pl.pabilo8.immersiveintelligence.common.item.mechanical.ItemIIMotorBelt.MotorBelt;
import pl.pabilo8.immersiveintelligence.common.util.IIReference;
import pl.pabilo8.immersiveintelligence.common.util.ResLoc;
import pl.pabilo8.immersiveintelligence.common.util.sound.AdvancedSounds.MultiSound;

/**
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 29.12.2019
 */
public class IIMotorBeltType extends MotorBeltType
{
	private final MotorBelt type;

	public IIMotorBeltType(MotorBelt type)
	{
		this.type = type;
	}

	//--- Belt Properties ---//

	@Override
	public String getBeltCategory()
	{
		return type.category;
	}

	@Override
	public String getName()
	{
		return type.getName();
	}

	@Override
	public int getLength()
	{
		return type.length;
	}

	@Override
	public int getMaxTorque()
	{
		return type.maxTorque;
	}

	@Override
	public float getTorqueLoss()
	{
		return type.torqueLoss;
	}

	@Override
	public int getWidth()
	{
		return type.width;
	}

	@Override
	public ItemStack getBrokenDrop()
	{
		return type.dropItem.getExampleStack();
	}

	@Override
	public ItemStack getWireCoil()
	{
		return new ItemStack(IIContent.itemMotorBelt, 1, type.ordinal());
	}

	//--- Models and Sounds ---//

	@SideOnly(Side.CLIENT)
	@Override
	public ResourceLocation getModelPath()
	{
		return IIReference.RES_BLOCK_MODEL.with("motor_belt/%1$s_%2$s")
				.with(getBeltCategory().toLowerCase(), getName().toLowerCase())
				.withExtension(ResLoc.EXT_OBJ);
	}

	@Override
	public SoundEvent getBreakSound()
	{
		return getBeltCategory().equals(IIRotaryUtils.BELT_CATEGORY)?IISounds.motorBeltBreak: IISounds.trackBreak;
	}

	@Override
	public MultiSound getLoopSound()
	{
		return getBeltCategory().equals(IIRotaryUtils.BELT_CATEGORY)?IISounds.motorBeltLoop: IISounds.trackLoop;
	}
}
