package pl.pabilo8.immersiveintelligence.common.util.block;

import blusunrize.immersiveengineering.api.tool.ChemthrowerHandler;
import blusunrize.immersiveengineering.api.tool.ChemthrowerHandler.ChemthrowerEffect;
import blusunrize.immersiveengineering.api.tool.ChemthrowerHandler.ChemthrowerEffect_Potion;
import blusunrize.immersiveengineering.common.util.IEDamageSources;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fluids.BlockFluidClassic;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import pl.pabilo8.immersiveintelligence.ImmersiveIntelligence;
import pl.pabilo8.immersiveintelligence.api.protection.protection.ProtectionHandler;
import pl.pabilo8.immersiveintelligence.common.IIContent;
import pl.pabilo8.immersiveintelligence.common.entity.ammo.component.EntityGasCloud;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.function.Function;

/**
 * @author Pabilo8 (pabilo@iiteam.net)
 * @author Kingcavespider1
 * @since 10.07.2019.
 * @since 07.05.2020
 */
public class BlockIIFluid extends BlockFluidClassic
{
	public boolean isAcid, isGasseous;
	private int flammability = 0;
	private int fireSpread = 0;
	private PotionEffect[] potionEffects;
	private ChemthrowerEffect chemthrowerEffect = null;

	public BlockIIFluid(String name, Fluid fluid, Material material)
	{
		super(fluid, material);
		this.setUnlocalizedName(ImmersiveIntelligence.MODID+"."+name);
		this.setCreativeTab(IIContent.II_CREATIVE_TAB);
		IIContent.BLOCKS.add(this);
		isAcid = name.endsWith("acid");
		isGasseous = fluid.isGaseous();
	}

	public BlockIIFluid setFlammability(int flammability, int fireSpread)
	{
		this.flammability = flammability;
		this.fireSpread = fireSpread;
		return this;
	}

	public BlockIIFluid setPotionEffects(PotionEffect... potionEffects)
	{
		this.potionEffects = potionEffects;
		return this;
	}

	@Override
	public int place(World world, BlockPos pos, @Nonnull FluidStack fluidStack, boolean doPlace)
	{
		if(isGasseous&&doPlace&&fluidStack.amount > 0)
		{
			FluidUtil.destroyBlockOnFluidPlacement(world, pos);
			world.spawnEntity(new EntityGasCloud(world, pos.getX(), pos.getY(), pos.getZ(), fluidStack));
			return fluidStack.amount;
		}

		return super.place(world, pos, fluidStack, doPlace);
	}

	@Override
	public int getFlammability(IBlockAccess world, BlockPos pos, EnumFacing face)
	{
		return this.flammability;
	}

	@Override
	public int getFireSpreadSpeed(IBlockAccess world, BlockPos pos, EnumFacing face)
	{
		return fireSpread;
	}

	@Override
	public boolean isFlammable(IBlockAccess world, BlockPos pos, EnumFacing face)
	{
		return this.flammability > 0;
	}


	@Override
	public void onEntityCollidedWithBlock(World world, BlockPos pos, IBlockState state, Entity entity)
	{
		if(potionEffects!=null&&entity instanceof EntityLivingBase)
		{
			for(PotionEffect effect : potionEffects)
				if(effect!=null)
					((EntityLivingBase)entity).addPotionEffect(new PotionEffect(effect));

			if(isAcid&&!ProtectionHandler.isProtectedFromAcid((EntityLivingBase)entity))
				entity.attackEntityFrom(IEDamageSources.acid, 2);
		}
	}

	public void addToChemthrower()
	{
		if(chemthrowerEffect==null&&potionEffects!=null)
			this.chemthrowerEffect = isAcid?new ChemthrowerEffect_Acid(potionEffects): new ChemthrowerEffect_Potion(null, 0, potionEffects);
		if(chemthrowerEffect!=null)
			ChemthrowerHandler.registerEffect(this.definedFluid, chemthrowerEffect);
		if(flammability > 0)
			ChemthrowerHandler.registerFlammable(this.definedFluid);
	}

	public void setChemthrowerEffect(Function<PotionEffect[], ChemthrowerEffect> effectFunction)
	{
		this.chemthrowerEffect = effectFunction.apply(this.potionEffects);
	}

	public void setChemthrowerEffect(ChemthrowerEffect chemthrowerEffect)
	{
		this.chemthrowerEffect = chemthrowerEffect;
	}

	public static class ChemthrowerEffect_Acid extends ChemthrowerEffect_Potion
	{
		public ChemthrowerEffect_Acid(PotionEffect... effects)
		{
			super(IEDamageSources.acid, 2, effects);
		}

		@Override
		public void applyToEntity(EntityLivingBase target, @Nullable EntityPlayer shooter, ItemStack thrower, Fluid fluid)
		{
			if(!ProtectionHandler.isProtectedFromAcid(target))
				super.applyToEntity(target, shooter, thrower, fluid);
		}
	}

}
