package pl.pabilo8.immersiveintelligence.common.compat;

import com.comd.im.entity.EntityCannonAmmo;
import com.comd.im.entity.EntityMotocarette;
import com.comd.im.entity.EntityRifleBullet;
import com.comd.im.entity.EntityTank;
import com.comd.im.init.InitBlocks;
import com.comd.im.reference.Reference;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.util.DamageSource;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import pl.pabilo8.immersiveintelligence.api.ammo.PenetrationRegistry;
import pl.pabilo8.immersiveintelligence.api.ammo.PenetrationRegistry.ISpecialAmmoDamageHandler;
import pl.pabilo8.immersiveintelligence.api.ammo.enums.CoreType;
import pl.pabilo8.immersiveintelligence.api.ammo.enums.PenetrationHardness;
import pl.pabilo8.immersiveintelligence.api.ammo.penetration.PenetrationHandlerMetal;
import pl.pabilo8.immersiveintelligence.common.IIContent;
import pl.pabilo8.immersiveintelligence.common.IISounds;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.tileentity.emplacement.task.target.filter.TargetEntityType;
import pl.pabilo8.immersiveintelligence.common.entity.ammo.types.EntityAmmoProjectile;

import javax.annotation.Nullable;

/**
 * Registers block penetration, vehicle targeting and projectile damage for Immersive Mechanic.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @updated 29.12.2026
 * @since 21.12.2026
 */
public class ImmersiveMechanicHelper extends IICompatModule implements ISpecialAmmoDamageHandler
{
	@Override
	public String getName()
	{
		return Reference.MODID;
	}

	@Override
	public void preInit()
	{
	}

	@Override
	public void registerRecipes()
	{
	}

	@Override
	public void init()
	{
		PenetrationRegistry.registerSpecialAmmoDamageHandler(EntityTank.class, this);
		PenetrationRegistry.registerSpecialAmmoDamageHandler(EntityMotocarette.class, this);
		TargetEntityType.registerVehiclePredicate(ImmersiveMechanicHelper::isVehicle);

		// Immersive Mechanic registers only some ores in the Ore Dictionary during init.
		registerLike(Blocks.IRON_ORE, InitBlocks.SULFUR_ORE_BLOCK, InitBlocks.COPPER_ORE_BLOCK,
				InitBlocks.TIN_ORE_BLOCK, InitBlocks.BAUXITE_ORE_BLOCK);
		registerLike(Blocks.STONE, InitBlocks.LIMESTONE, InitBlocks.POLISHED_LIMESTONE);
		registerLike(Blocks.STONEBRICK, InitBlocks.LIMESTONE_ROUGH_BRICK, InitBlocks.LIMESTONE_BRICK);

		PenetrationRegistry.batchRegisterHandler(PenetrationHandlerMetal.get("bronze"), InitBlocks.BRONZE_BLOCK);
		PenetrationRegistry.batchRegisterHandler(PenetrationHandlerMetal.create("durabronze", PenetrationHardness.IRON, 1.33f, 250f),
				InitBlocks.DURABRONZE_BLOCK);
		PenetrationRegistry.batchRegisterHandler(PenetrationHandlerMetal.get("iron"), InitBlocks.IRON_FRAME);
		registerLike(IIContent.blockGearbox, InitBlocks.CLOCK_BLOCK, InitBlocks.MECH_BLOCK);
		registerLike(IIContent.blockMetalDevice, InitBlocks.KILN_CONTROLLER, InitBlocks.INDUSTRIAL_WORKBENCH, InitBlocks.WORKBENCH_DUMMY);
		registerLike(IIContent.blockMetalMultiblock0, InitBlocks.VEHICLE_ASSEMBLER);
	}

	@Override
	public void postInit()
	{
	}

	private static void registerLike(@Nullable Block source, Block... blocks)
	{
		if(source!=null)
			PenetrationRegistry.batchRegisterHandler(PenetrationRegistry.getPenetrationHandler(source.getDefaultState()), blocks);
	}

	private static boolean isVehicle(Entity entity)
	{
		return (entity instanceof EntityTank||entity instanceof EntityMotocarette)
				&&entity.isEntityAlive()&&entity.canBeCollidedWith();
	}

	@Override
	@Nullable
	public RayTraceResult trace(EntityAmmoProjectile projectile, Entity entity, Vec3d start, Vec3d end,
								@Nullable RayTraceResult defaultHit)
	{
		if(defaultHit==null||!isVehicle(entity))
			return null;
		Entity owner = projectile.getOwner();
		return owner==entity||(owner!=null&&owner.getRidingEntity()==entity)?null: defaultHit;
	}

	@Override
	public boolean handleDamage(EntityAmmoProjectile projectile, RayTraceResult hit)
	{
		Entity vehicle = hit.entityHit;
		if(!isVehicle(vehicle))
			return false;

		if(!projectile.world.isRemote)
		{
			float damage = projectile.getDamage();
			if(damage > 0&&Float.isFinite(damage))
				attack(projectile, vehicle, hit.hitVec, damage);
		}
		projectile.detonate();
		return true;
	}

	private static void attack(EntityAmmoProjectile projectile, Entity vehicle, Vec3d impact, float damage)
	{
		boolean cannon = projectile.getAmmoType().getCaliber() >= IIContent.itemAmmoAutocannon.getCaliber();
		Entity source = cannon?new EntityCannonAmmo(projectile.world): new EntityRifleBullet(projectile.world);
		source.setPosition(impact.x, impact.y, impact.z);

		//Increase vehicle damage for shaped type cores
		CoreType coreType = projectile.getCoreType();
		if(coreType==CoreType.SHAPED||coreType==CoreType.SHAPED_SABOT)
			damage *= 1.5f;

		boolean damaged = vehicle.attackEntityFrom(DamageSource.causeThrownDamage(source, projectile.getOwner()), damage);
		if(damaged)
			vehicle.hurtResistantTime = 0;
		projectile.world.playSound(null, impact.x, impact.y, impact.z,
				damaged?IISounds.hitMetal.getImpactSound(): IISounds.hitMetal.getRicochetSound(),
				SoundCategory.NEUTRAL, 1f, 1f);
	}
}
