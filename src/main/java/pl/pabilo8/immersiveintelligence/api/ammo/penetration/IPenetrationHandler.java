package pl.pabilo8.immersiveintelligence.api.ammo.penetration;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import pl.pabilo8.immersiveintelligence.api.ammo.enums.HitEffect;
import pl.pabilo8.immersiveintelligence.api.ammo.enums.PenetrationHardness;

import javax.annotation.Nullable;

/**
 * Defines penetration and optional burnt-state behaviour for a material.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @updated 29.12.2026
 * @since 27.03.2024
 */
public interface IPenetrationHandler
{
	/**
	 * @return hardness - the block's resistance to penetration
	 */
	PenetrationHardness getPenetrationHardness();

	/**
	 * @return integrity - the block's hp
	 */
	float getIntegrity();

	/**
	 * @return density (constant resistance multiplier)
	 */
	float getThickness();

	@Nullable
	default SoundEvent getSpecialSound(HitEffect effect)
	{
		return null;
	}

	boolean canRicochet();

	boolean canBeDamaged();

	@Nullable
	String getDebrisParticle();

	@Nullable
	default String getImpactParticle()
	{
		return getDebrisParticle();
	}

	@Nullable
	default String getRicochetParticle()
	{
		return null;
	}

	/**
	 * @return true if this material can change to a burnt block state
	 */
	default boolean hasFlammableVariant()
	{
		return false;
	}

	/**
	 * Gets the burnt replacement for a block state.
	 *
	 * @param state current block state
	 * @return replacement state, or {@code null} if this state has no replacement
	 */
	@Nullable
	default IBlockState getFlammableVariant(IBlockState state)
	{
		return null;
	}

	/**
	 * Returns the burnt state if the heat source reaches the material threshold in kelvin.
	 */
	@Nullable
	default IBlockState getFlammableVariant(IBlockState state, int temperature)
	{
		int minimum = switch(getPenetrationHardness())
		{
			case ROCK, BRICKS, WEAK_METAL -> 1300;
			case GROUND -> 900;
			case WOOD -> 500;
			case FOLIAGE, FRAGILE -> 250;
			default -> 2500;
		};
		return temperature >= minimum?getFlammableVariant(state): null;
	}

	/**
	 * Replaces the block after a successful burn. Multi-part blocks can replace all parts here.
	 */
	default boolean placeBurntBlock(World world, BlockPos pos, IBlockState burnt, int flags)
	{
		return world.setBlockState(pos, burnt, flags);
	}
}
