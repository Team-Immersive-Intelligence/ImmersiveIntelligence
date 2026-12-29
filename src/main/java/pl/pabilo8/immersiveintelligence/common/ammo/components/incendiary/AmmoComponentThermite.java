package pl.pabilo8.immersiveintelligence.common.ammo.components.incendiary;

import blusunrize.immersiveengineering.api.crafting.IngredientStack;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import pl.pabilo8.immersiveintelligence.api.ammo.enums.ComponentEffectShape;
import pl.pabilo8.immersiveintelligence.api.ammo.enums.ComponentRole;
import pl.pabilo8.immersiveintelligence.api.ammo.parts.AmmoComponent;
import pl.pabilo8.immersiveintelligence.common.util.IIColor;

import javax.annotation.Nullable;

/**
 * @author Avalon (avalon@iiteam.net)
 * @since 29.12.2026
 */
public class AmmoComponentThermite extends AmmoComponent
{
	public AmmoComponentThermite()
	{
		super("thermite", 2.5f, ComponentRole.INCENDIARY, IIColor.fromPackedRGB(0x9b4b31), 2);
	}

	@Override
	public IngredientStack getMaterial()
	{
		return new IngredientStack("dustThermite");
	}

	@Override
	public void onEffect(World world, Vec3d pos, Vec3d dir, ComponentEffectShape shape, NBTTagCompound tag, float size, float multiplier, @Nullable Entity owner)
	{
	}
}
