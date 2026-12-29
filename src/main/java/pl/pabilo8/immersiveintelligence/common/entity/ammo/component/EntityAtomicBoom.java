package pl.pabilo8.immersiveintelligence.common.entity.ammo.component;

import com.elytradev.mirage.event.GatherLightsEvent;
import com.elytradev.mirage.lighting.IEntityLightEventConsumer;
import com.elytradev.mirage.lighting.Light;
import com.google.common.collect.ImmutableSet;
import io.netty.buffer.ByteBuf;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.fml.common.Optional;
import net.minecraftforge.fml.common.Optional.Interface;
import net.minecraftforge.fml.common.registry.IEntityAdditionalSpawnData;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import pl.pabilo8.immersiveintelligence.api.ammo.PenetrationRegistry;
import pl.pabilo8.immersiveintelligence.api.ammo.penetration.IPenetrationHandler;
import pl.pabilo8.immersiveintelligence.api.protection.protection.RadiationHandler;
import pl.pabilo8.immersiveintelligence.api.protection.protection.capability.IRadiationEmitter;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Weapons.AtomicExplosion;
import pl.pabilo8.immersiveintelligence.common.IIContent;
import pl.pabilo8.immersiveintelligence.common.IIPotions;
import pl.pabilo8.immersiveintelligence.common.util.IIMath;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Applies residual heat, fallout and the expanding scorch wave after an atomic explosion.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @updated 28.12.2026
 * @since 19.12.2020
 */
@Interface(iface = "com.elytradev.mirage.lighting.IEntityLightEventConsumer", modid = "mirage")
public class EntityAtomicBoom extends Entity implements IEntityAdditionalSpawnData, IEntityLightEventConsumer, IRadiationEmitter
{
	private static final int LIFETIME = 400, WAVE_DELAY = 20, WAVE_DURATION = 40;
	private static final Set<Material> FRAGILE = ImmutableSet.of(Material.WOOD, Material.CLOTH, Material.CARPET,
			Material.CORAL, Material.GLASS, Material.SNOW, Material.CRAFTED_SNOW, Material.WEB, Material.CAKE,
			Material.CIRCUITS, Material.PACKED_ICE, Material.ICE);

	private final Map<IBlockState, IPenetrationHandler> handlers = new IdentityHashMap<>();
	public float size = 0;
	public int progress = 0;
	private boolean falloutRegistered = false;

	public EntityAtomicBoom(World world)
	{
		super(world);
	}

	public EntityAtomicBoom(World world, float size)
	{
		this(world);
		this.size = size;
	}

	@Override
	public void onUpdate()
	{
		super.onUpdate();
		if(world.isRemote)
			return;

		BlockPos centre = getPosition();
		if(!falloutRegistered)
		{
			if(getRadiationRadius() > 0)
				RadiationHandler.INSTANCE.addOrIncreaseRadiationCenter(world, centre, getRadiationRadius(), Math.max(1f, size));
			falloutRegistered = true;
		}

		float heat = AtomicExplosion.heatRadius*size;
		if(heat > 0&&progress%10==0)
			for(EntityLivingBase entity : world.getEntitiesWithinAABB(EntityLivingBase.class, new AxisAlignedBB(centre).grow(heat)))
				if(entity.getDistanceSqToCenter(centre) <= heat*heat&&!entity.isPotionActive(IIPotions.nuclearHeat))
					entity.addPotionEffect(new PotionEffect(IIPotions.nuclearHeat, LIFETIME, 0, false, false));

		int step = progress-WAVE_DELAY;
		if(step > 0&&step <= WAVE_DURATION)
			applyWave(centre, step);

		if(++progress > LIFETIME)
			setDead();
	}

	private void applyWave(BlockPos centre, int step)
	{
		int maxRadius = Math.max(AtomicExplosion.heavyScorchRadius, Math.max(AtomicExplosion.scorchRadius, AtomicExplosion.blockRemovalRadius));
		double radius = maxRadius*(double)size;
		double radiusSq = radius*radius;
		if(size <= 0||radiusSq <= 0)
			return;

		// Sweep equal areas. Each column belongs to exactly one tick, including the centre.
		double innerSq = step==1?-1: radiusSq*(step-1)/WAVE_DURATION;
		double outerSq = step==WAVE_DURATION?radiusSq: radiusSq*step/WAVE_DURATION;
		int limit = IIMath.floor(Math.sqrt(outerSq));
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for(int dx = -limit; dx <= limit; dx++)
		{
			int dxSq = IIMath.pow2(dx);
			int edge = IIMath.floor(Math.sqrt(outerSq-dxSq));
			for(int dz = -edge; dz <= edge; dz++)
			{
				int horizontalSq = dxSq+IIMath.pow2(dz);
				if(horizontalSq <= innerSq)
					continue;

				double scale = size*(1-0.15*rand.nextFloat());
				double edgeRadius = maxRadius*scale;
				if(horizontalSq > edgeRadius*edgeRadius)
					continue;

				int x = centre.getX()+dx, z = centre.getZ()+dz;
				Chunk chunk = world.getChunkProvider().getLoadedChunk(x>>4, z>>4);
				if(chunk!=null)
				{
					int height = IIMath.floor(Math.sqrt(edgeRadius*edgeRadius-horizontalSq));
					scorchOrbColumn(chunk, pos.setPos(x, centre.getY(), z), horizontalSq, height, scale);
				}
			}
		}

		// Each wave ends when the sweep reaches its configured radius.
		clearWaveDrops(centre, AtomicExplosion.heavyScorchRadius, innerSq, outerSq);
		clearWaveDrops(centre, AtomicExplosion.scorchRadius, innerSq, outerSq);
		clearWaveDrops(centre, AtomicExplosion.blockRemovalRadius, innerSq, outerSq);
	}

	private void clearWaveDrops(BlockPos centre, int baseRadius, double innerSq, double outerSq)
	{
		double radius = baseRadius*(double)size;
		double radiusSq = radius*radius;
		if(radius <= 0||radiusSq <= innerSq||radiusSq > outerSq)
			return;

		for(EntityItem item : world.getEntitiesWithinAABB(EntityItem.class, new AxisAlignedBB(centre).grow(radius)))
			if(item.getDistanceSqToCenter(centre) <= radiusSq)
				item.setDead();
	}

	// Process one vertical slice of the orb. Only the outer waves need a surface check.
	private void scorchOrbColumn(Chunk chunk, BlockPos.MutableBlockPos pos, int horizontalSq, int height, double scale)
	{
		int x = pos.getX(), centreY = pos.getY(), z = pos.getZ();
		double innerRadius = AtomicExplosion.heavyScorchRadius*scale;
		double middleRadius = AtomicExplosion.scorchRadius*scale;
		double outerRadius = AtomicExplosion.blockRemovalRadius*scale;
		double innerSq = innerRadius*innerRadius;
		double outerSq = outerRadius*outerRadius;
		int bottom = Math.max(0, centreY-height);
		int top = Math.min(chunk.getTopFilledSegment()+15, centreY+height);
		for(int y = top; y >= bottom; y--)
		{
			IBlockState state = chunk.getBlockState(x, y, z);
			Material material = state.getMaterial();
			Block block = state.getBlock();
			if(material==Material.AIR||block==IIContent.blockScorchedPanel||block==IIContent.blockScorchedSlab)
				continue;

			int distanceSq = horizontalSq+IIMath.pow2(y-centreY);
			boolean inOrb = innerSq > 0&&distanceSq <= innerSq;
			if(block==Blocks.WATER||block==Blocks.FLOWING_WATER)
			{
				if(inOrb&&AtomicExplosion.vaporizeWater)
					world.setBlockState(pos.setPos(x, y, z), Blocks.AIR.getDefaultState(), 2);
				continue;
			}
			if(!inOrb&&(material==Material.GROUND||material==Material.SAND||block==Blocks.STONE||block==Blocks.STAINED_HARDENED_CLAY)
					&&chunk.getBlockState(x, y+1, z).isOpaqueCube())
				continue;

			IPenetrationHandler handler = handlers.computeIfAbsent(state, PenetrationRegistry::getPenetrationHandler);
			pos.setPos(x, y, z);
			if(!handler.hasFlammableVariant())
			{
				if(outerSq > 0&&distanceSq <= outerSq&&block!=IIContent.blockScorched&&FRAGILE.contains(material))
					world.setBlockToAir(pos);
				continue;
			}

			// Only the middle wave scorches soil. Only the inner wave scorches rock.
			double distance = Math.sqrt(distanceSq);
			int inner = waveTemperature(AtomicExplosion.innerTemperature, innerRadius, distance);
			int middle = waveTemperature(AtomicExplosion.middleTemperature, middleRadius, distance);
			int temperature = switch(handler.getPenetrationHardness())
			{
				case GROUND -> middle;
				case ROCK, BRICKS -> inner;
				default -> Math.max(Math.max(inner, middle), waveTemperature(AtomicExplosion.outerTemperature, outerRadius, distance));
			};
			IBlockState burnt = handler.getFlammableVariant(state, temperature);
			if(burnt==null||burnt==state)
				continue;
			// Only the full heat of the inner wave can burn the replacement again.
			if(inner > 0&&inner==AtomicExplosion.innerTemperature)
			{
				IPenetrationHandler next = handlers.computeIfAbsent(burnt, PenetrationRegistry::getPenetrationHandler);
				IBlockState second = next.getFlammableVariant(burnt, temperature);
				if(second!=null)
					burnt = second;
			}
			handler.placeBurntBlock(world, pos, burnt, 2);
		}
	}

	private static int waveTemperature(int temperature, double radius, double distance)
	{
		if(radius <= 0||distance > radius)
			return 0;
		int range = AtomicExplosion.edgeCoolingRange;
		double depth = radius-distance;
		if(depth >= range)
			return temperature;
		return Math.max(0, temperature-(int)Math.round(AtomicExplosion.edgeTemperatureDrop*(1-depth/range)));
	}

	@Override
	public float getBrightness()
	{
		return 15;
	}

	@Override
	protected void entityInit()
	{

	}

	@Override
	protected void readEntityFromNBT(NBTTagCompound compound)
	{
		size = compound.getFloat("size");
		progress = compound.getInteger("progress");
		falloutRegistered = compound.getBoolean("falloutRegistered");
	}

	@Override
	protected void writeEntityToNBT(NBTTagCompound compound)
	{
		compound.setFloat("size", size);
		compound.setInteger("progress", progress);
		compound.setBoolean("falloutRegistered", falloutRegistered);
	}

	@SideOnly(Side.CLIENT)
	@Override
	public boolean isInRangeToRenderDist(double distance)
	{
		return true;
	}

	//--- IRadiationEmitter ---//

	@Override
	public float getRadiationRadius()
	{
		return AtomicExplosion.radiationRadius*size;
	}

	@Override
	public float getRadiationStrength()
	{
		return Math.max(1f, size*4f);
	}

	@Override
	public boolean isRadiationActive()
	{
		return !isDead&&progress <= LIFETIME&&getRadiationRadius() > 0;
	}

	@Override
	public void writeSpawnData(ByteBuf buffer)
	{
		buffer.writeFloat(size);
		buffer.writeInt(progress);
	}

	@Override
	public void readSpawnData(ByteBuf buffer)
	{
		size = buffer.readFloat();
		progress = buffer.readInt();
	}

	@Override
	@SideOnly(Side.CLIENT)
	@Optional.Method(modid = "mirage")
	public void gatherLights(GatherLightsEvent gatherLightsEvent, Entity entity)
	{
		gatherLightsEvent.add(Light.builder().pos(this).radius(32*size).color(1, 1, 1).build());
	}
}
