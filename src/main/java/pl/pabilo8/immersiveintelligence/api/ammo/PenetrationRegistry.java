package pl.pabilo8.immersiveintelligence.api.ammo;

import blusunrize.immersiveengineering.common.IEContent;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLog;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.common.IPlantable;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import pl.pabilo8.immersiveintelligence.api.ammo.enums.PenetrationHardness;
import pl.pabilo8.immersiveintelligence.api.ammo.penetration.*;
import pl.pabilo8.immersiveintelligence.common.IIContent;
import pl.pabilo8.immersiveintelligence.common.IISounds;
import pl.pabilo8.immersiveintelligence.common.IIUtils;
import pl.pabilo8.immersiveintelligence.common.block.simple.BlockIIConcreteDecoration.ConcreteDecorations;
import pl.pabilo8.immersiveintelligence.common.entity.ammo.types.EntityAmmoProjectile;
import pl.pabilo8.immersiveintelligence.common.util.IIStringUtil;

import javax.annotation.Nullable;
import java.util.*;
import java.util.Map.Entry;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Registers penetration properties and special ammunition damage handlers.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @updated 23.11.2026
 * @ii-approved 0.3.1
 * @since 05.03.2020
 */
public class PenetrationRegistry
{
	public static final String PARTICLE_DEBRIS_PEBBLE = "debris/pebble";
	//Explosion Debris
	public static final String PARTICLE_DEBRIS_BRANCH_LEAF = "debris/branch_leaf";
	public static final String PARTICLE_DEBRIS_BRANCH_NEEDLE = "debris/branch_needle";
	public static final String PARTICLE_DEBRIS_BRANCH_CACTUS = "debris/branch_cactus";
	public static final String PARTICLE_DEBRIS_BRICK = "debris/brick";
	public static final String PARTICLE_DEBRIS_BRICK_BIG = "debris/big_brick";
	public static final String PARTICLE_DEBRIS_CLOTH = "debris/cloth";
	public static final String PARTICLE_DEBRIS_FLESH = "debris/flesh";
	public static final String PARTICLE_DEBRIS_METAL = "debris/metal";
	public static final String PARTICLE_DEBRIS_GLASS = "debris/glass";
	public static final String PARTICLE_DEBRIS_PLANK = "debris/plank";
	public static final String PARTICLE_DEBRIS_STRAW = "debris/straw";
	public static final String PARTICLE_DEBRIS_MECHANICAL = "debris/rivet";
	public static final String PARTICLE_DEBRIS_LIGHT_MACHINE = "debris/light_machine";
	public static final String PARTICLE_DEBRIS_HEAVY_MACHINE = "debris/heavy_machine";
	/**
	 * Default penetration handler used as fallback
	 */
	private static final IPenetrationHandler DEFAULT = PenetrationHandler.builder(PenetrationHardness.ROCK, 1f, 150f, PARTICLE_DEBRIS_PEBBLE).build();
	/**
	 * Registry of PenetrationHandlers for entities
	 */
	private static final HashMap<Predicate<Entity>, IPenetrationHandler> REGISTERED_ENTITIES = new HashMap<>();
	/**
	 * Special ammunition damage handlers indexed by entity class.
	 */
	private static final HashMap<Class<? extends Entity>, ISpecialAmmoDamageHandler> SPECIAL_AMMO_DAMAGE_HANDLERS = new HashMap<>();
	/**
	 * Registry of PenetrationHandlers for blocks
	 */
	private static final HashMap<Predicate<IBlockState>, IPenetrationHandler> REGISTERED_BLOCKS = new HashMap<>();
	/**
	 * Registry of PenetrationHandlers for block materials
	 */
	private static final LinkedHashMap<Predicate<Material>, IPenetrationHandler> REGISTERED_MATERIALS = new LinkedHashMap<>();

	public static void init()
	{
		//Bedrock
		registerState(state -> state.getBlock().blockHardness==-1, new PenetrationHandlerInvulnerable());
		//Fluids
		for(Fluid fluid : FluidRegistry.getRegisteredFluids().values())
		{
			Block fluidBlock = fluid.getBlock();
			if(fluidBlock!=null)
				registerState(state -> state.getBlock()==fluidBlock, new PenetrationHandlerFluid(fluid));
		}

		//Fragile metals
		registerMetalMaterial(PenetrationHandlerMetal.create("aluminum", PenetrationHardness.FRAGILE, 1.0f, 150f));
		registerMetalMaterial(PenetrationHandlerMetal.create("tin", PenetrationHardness.FRAGILE, 0.75f, 150f));
		registerMetalMaterial(PenetrationHandlerMetal.create("zinc", PenetrationHardness.FRAGILE, 0.75f, 150f));
		registerMetalMaterial(PenetrationHandlerMetal.create("copper", PenetrationHardness.FRAGILE, 1.0f, 150f));
		registerMetalMaterial(PenetrationHandlerMetal.create("gold", PenetrationHardness.FRAGILE, 1.0f, 150f));
		registerMetalMaterial(PenetrationHandlerMetal.create("silver", PenetrationHardness.FRAGILE, 1.0f, 150f));
		registerMetalMaterial(PenetrationHandlerMetal.create("platinum", PenetrationHardness.FRAGILE, 1.0f, 150f));

		//More durable metals
		registerMetalMaterial(PenetrationHandlerMetal.create("brass", PenetrationHardness.WEAK_METAL, 1.25f, 150f));
		registerMetalMaterial(PenetrationHandlerMetal.create("bronze", PenetrationHardness.WEAK_METAL, 1.25f, 150f));
		registerMetalMaterial(PenetrationHandlerMetal.create("invar", PenetrationHardness.WEAK_METAL, 1.25f, 150f));
		registerMetalMaterial(PenetrationHandlerMetal.create("constantan", PenetrationHardness.WEAK_METAL, 1.33f, 150f));
		registerMetalMaterial(PenetrationHandlerMetal.create("electrum", PenetrationHardness.WEAK_METAL, 1.33f, 150f));

		//Steel and tougher
		registerMetalMaterial(PenetrationHandlerMetal.create("lead", PenetrationHardness.IRON, 1.33f, 200f));
		registerMetalMaterial(PenetrationHandlerMetal.create("iron", PenetrationHardness.IRON, 1.33f, 250f));
		registerMetalMaterial(PenetrationHandlerMetal.create("steel", PenetrationHardness.STEEL, 1.5f, 300f));
		registerMetalMaterial(PenetrationHandlerMetal.create("tungsten", PenetrationHardness.TUNGSTEN, 1.5f, 350f));
		REGISTERED_MATERIALS.put(material -> material==Material.ANVIL, PenetrationHandlerMetal.get("iron"));
		REGISTERED_MATERIALS.put(material -> material==Material.IRON, PenetrationHandlerMetal.get("iron"));

		//Multiblocks and machines
		PenetrationHandler penHandlerWoodenMechanical = PenetrationHandler.builder(PenetrationHardness.IRON, 1f, 250, PARTICLE_DEBRIS_MECHANICAL)
				.withHitSound(IISounds.hitWood)
				.build();
		PenetrationHandler penHandlerMechanical = PenetrationHandler.builder(PenetrationHardness.IRON, 1f, 250, PARTICLE_DEBRIS_MECHANICAL)
				.withHitSound(IISounds.hitMetal)
				.withImpactParticle("debris/metal_hit")
				.withRicochetParticle("debris/metal_ricochet")
				.build();
		PenetrationHandler penHandlerHeavyMachine = PenetrationHandler.builder(PenetrationHardness.STEEL, 1.3f, 350, PARTICLE_DEBRIS_HEAVY_MACHINE)
				.withHitSound(IISounds.hitMetal)
				.withImpactParticle("debris/metal_hit")
				.withRicochetParticle("debris/metal_ricochet")
				.build();
		PenetrationHandler penHandlerLightMachine = PenetrationHandler.builder(PenetrationHardness.STEEL, 1.1f, 200, PARTICLE_DEBRIS_LIGHT_MACHINE)
				.withHitSound(IISounds.hitMetal)
				.withImpactParticle("debris/metal_hit")
				.withRicochetParticle("debris/metal_ricochet")
				.build();

		batchRegisterHandler(penHandlerWoodenMechanical, IIContent.blockWoodenMultiblock);
		batchRegisterHandler(penHandlerMechanical, IEContent.blockMetalMultiblock,
				IIContent.blockMechanicalConnector, IIContent.blockGearbox, IIContent.blockMechanicalDevice, IIContent.blockMechanicalDevice1);
		batchRegisterHandler(penHandlerHeavyMachine, IEContent.blockMetalMultiblock,
				IIContent.blockMetalMultiblock0, IIContent.blockMetalMultiblock1);
		batchRegisterHandler(penHandlerLightMachine,
				IEContent.blockMetalDecoration0, IEContent.blockMetalDecoration1, IEContent.blockMetalDecoration2,
				IEContent.blockMetalDevice0, IEContent.blockMetalDevice1,
				IIContent.blockDataConnector, IIContent.blockMetalDevice, IIContent.blockMetalDevice1,
				IIContent.blockMetalDecoration);

		//Concrete
		registerState(state -> state.getBlock()==IIContent.blockConcreteDecoration&&state.getValue(IIContent.blockConcreteDecoration.property)==ConcreteDecorations.UBERCONCRETE,
				PenetrationHandler.builder(PenetrationHardness.UBERCONCRETE, 3f, 350, PARTICLE_DEBRIS_BRICK_BIG)
						.withHitSound(IISounds.hitStone)
						.build()
		);
		registerState(state -> state.getBlock()==IIContent.blockConcreteSlabs&&state.getValue(IIContent.blockConcreteSlabs.property)==ConcreteDecorations.UBERCONCRETE,
				PenetrationHandler.builder(PenetrationHardness.UBERCONCRETE, 3f, 350, PARTICLE_DEBRIS_BRICK_BIG)
						.withHitSound(IISounds.hitStone)
						.build()
		);
		registerState(state -> state.getBlock()==IIContent.blockIIConcreteStairs[ConcreteDecorations.UBERCONCRETE.ordinal()],
				PenetrationHandler.builder(PenetrationHardness.UBERCONCRETE, 3f, 350, PARTICLE_DEBRIS_BRICK_BIG)
						.withHitSound(IISounds.hitStone)
						.build()
		);
		registerState(state -> state.getBlock()==IIContent.blockConcreteDecoration&&state.getValue(IIContent.blockConcreteDecoration.property)==ConcreteDecorations.UBERCONCRETE_GRAY,
				PenetrationHandler.builder(PenetrationHardness.UBERCONCRETE, 3f, 350, PARTICLE_DEBRIS_BRICK_BIG)
						.withHitSound(IISounds.hitStone)
						.build()
		);
		registerState(state -> state.getBlock()==IIContent.blockConcreteSlabs&&state.getValue(IIContent.blockConcreteSlabs.property)==ConcreteDecorations.UBERCONCRETE_GRAY,
				PenetrationHandler.builder(PenetrationHardness.UBERCONCRETE, 3f, 350, PARTICLE_DEBRIS_BRICK_BIG)
						.withHitSound(IISounds.hitStone)
						.build()
		);
		registerState(state -> state.getBlock()==IIContent.blockIIConcreteStairs[ConcreteDecorations.UBERCONCRETE_GRAY.ordinal()],
				PenetrationHandler.builder(PenetrationHardness.UBERCONCRETE, 3f, 350, PARTICLE_DEBRIS_BRICK_BIG)
						.withHitSound(IISounds.hitStone)
						.build()
		);
		registerState(state -> state.getBlock()==IIContent.blockConcreteDecoration&&state.getValue(IIContent.blockConcreteDecoration.property)==ConcreteDecorations.STURDY_CONCRETE_BRICKS,
				PenetrationHandler.builder(PenetrationHardness.PANZERCONCRETE, 2f, 250, PARTICLE_DEBRIS_BRICK_BIG)
						.withHitSound(IISounds.hitStone)
						.build()
		);
		registerState(state -> state.getBlock()==IIContent.blockConcreteSlabs&&state.getValue(IIContent.blockConcreteSlabs.property)==ConcreteDecorations.STURDY_CONCRETE_BRICKS,
				PenetrationHandler.builder(PenetrationHardness.PANZERCONCRETE, 2f, 250, PARTICLE_DEBRIS_BRICK_BIG)
						.withHitSound(IISounds.hitStone)
						.build()
		);
		registerState(state -> state.getBlock()==IIContent.blockIIConcreteStairs[ConcreteDecorations.STURDY_CONCRETE_BRICKS.ordinal()],
				PenetrationHandler.builder(PenetrationHardness.PANZERCONCRETE, 2f, 250, PARTICLE_DEBRIS_BRICK_BIG)
						.withHitSound(IISounds.hitStone)
						.build()
		);
		registerState(state -> state.getBlock()==IIContent.blockConcreteDecoration&&state.getValue(IIContent.blockConcreteDecoration.property)==ConcreteDecorations.STURDY_CONCRETE_BRICKS_GRAY,
				PenetrationHandler.builder(PenetrationHardness.PANZERCONCRETE, 2f, 250, PARTICLE_DEBRIS_BRICK_BIG)
						.withHitSound(IISounds.hitStone)
						.build()
		);
		registerState(state -> state.getBlock()==IIContent.blockConcreteSlabs&&state.getValue(IIContent.blockConcreteSlabs.property)==ConcreteDecorations.STURDY_CONCRETE_BRICKS_GRAY,
				PenetrationHandler.builder(PenetrationHardness.PANZERCONCRETE, 2f, 250, PARTICLE_DEBRIS_BRICK_BIG)
						.withHitSound(IISounds.hitStone)
						.build()
		);
		registerState(state -> state.getBlock()==IIContent.blockIIConcreteStairs[ConcreteDecorations.STURDY_CONCRETE_BRICKS_GRAY.ordinal()],
				PenetrationHandler.builder(PenetrationHardness.PANZERCONCRETE, 2f, 250, PARTICLE_DEBRIS_BRICK_BIG)
						.withHitSound(IISounds.hitStone)
						.build()
		);
		registerState(state -> state.getBlock()==IIContent.blockConcreteDecoration&&state.getValue(IIContent.blockConcreteDecoration.property)==ConcreteDecorations.CONCRETE_BRICKS,
				PenetrationHandler.builder(PenetrationHardness.CONCRETE, 1.33f, 200, PARTICLE_DEBRIS_BRICK)
						.withHitSound(IISounds.hitStone)
						.build()
		);
		registerState(state -> state.getBlock()==IIContent.blockConcreteSlabs&&state.getValue(IIContent.blockConcreteSlabs.property)==ConcreteDecorations.CONCRETE_BRICKS,
				PenetrationHandler.builder(PenetrationHardness.CONCRETE, 1.33f, 200, PARTICLE_DEBRIS_BRICK)
						.withHitSound(IISounds.hitStone)
						.build()
		);
		registerState(state -> state.getBlock()==IIContent.blockIIConcreteStairs[ConcreteDecorations.CONCRETE_BRICKS.ordinal()],
				PenetrationHandler.builder(PenetrationHardness.CONCRETE, 1.33f, 200, PARTICLE_DEBRIS_BRICK)
						.withHitSound(IISounds.hitStone)
						.build()
		);
		registerState(state -> state.getBlock()==IIContent.blockConcreteDecoration&&state.getValue(IIContent.blockConcreteDecoration.property)==ConcreteDecorations.CONCRETE_BRICKS_GRAY,
				PenetrationHandler.builder(PenetrationHardness.CONCRETE, 1.33f, 200, PARTICLE_DEBRIS_BRICK)
						.withHitSound(IISounds.hitStone)
						.build()
		);
		registerState(state -> state.getBlock()==IIContent.blockConcreteSlabs&&state.getValue(IIContent.blockConcreteSlabs.property)==ConcreteDecorations.CONCRETE_BRICKS_GRAY,
				PenetrationHandler.builder(PenetrationHardness.CONCRETE, 1.33f, 200, PARTICLE_DEBRIS_BRICK)
						.withHitSound(IISounds.hitStone)
						.build()
		);
		registerState(state -> state.getBlock()==IIContent.blockIIConcreteStairs[ConcreteDecorations.CONCRETE_BRICKS_GRAY.ordinal()],
				PenetrationHandler.builder(PenetrationHardness.CONCRETE, 1.33f, 200, PARTICLE_DEBRIS_BRICK)
						.withHitSound(IISounds.hitStone)
						.build()
		);
		registerState(iBlockState -> IIUtils.compareBlockstateOredict(iBlockState, "leadedConcrete"),
				PenetrationHandler.builder(PenetrationHardness.CONCRETE, 1.66f, 200, PARTICLE_DEBRIS_BRICK)
						.withHitSound(IISounds.hitStone)
						.build()
		);
		registerState(iBlockState -> IIUtils.compareBlockstateOredict(iBlockState, "concrete"),
				PenetrationHandler.builder(PenetrationHardness.CONCRETE, 1f, 150, PARTICLE_DEBRIS_PEBBLE)
						.withHitSound(IISounds.hitStone)
						.build()
		);

		//Bricks, Stone, Rocks
		registerState(state -> state.getBlock()==Blocks.BRICK_BLOCK||state.getBlock()==Blocks.BRICK_STAIRS||
						(state.getBlock().getRegistryName()!=null&&(state.getBlock().getRegistryName().toString().equals("minecraft:brick_slab")||state.getBlock().getRegistryName().toString().equals("minecraft:brick_slab2"))),
				PenetrationHandler.builder(PenetrationHardness.BRICKS, 1f, 250, PARTICLE_DEBRIS_BRICK)
						.withHitSound(IISounds.hitStone)
						.build()
		);
		registerState(state -> state.getBlock()==Blocks.STONEBRICK||state.getBlock()==Blocks.STONE_BRICK_STAIRS||
						(state.getBlock().getRegistryName()!=null&&(state.getBlock().getRegistryName().toString().equals("minecraft:stone_brick_slab")||state.getBlock().getRegistryName().toString().equals("minecraft:stone_brick_slab2"))),
				PenetrationHandler.builder(PenetrationHardness.BRICKS, 1f, 250, PARTICLE_DEBRIS_BRICK)
						.withHitSound(IISounds.hitStone)
						.build()
		);
		registerOre("stone", PenetrationHandler.builder(PenetrationHardness.ROCK, 1f, 200, PARTICLE_DEBRIS_PEBBLE)
				.withHitSound(IISounds.hitStone)
				.build()
		);
		registerOre("slabStone", PenetrationHandler.builder(PenetrationHardness.ROCK, 1f, 200, PARTICLE_DEBRIS_PEBBLE)
				.withHitSound(IISounds.hitStone)
				.build()
		);
		registerOre("stairStone", PenetrationHandler.builder(PenetrationHardness.ROCK, 1f, 200, PARTICLE_DEBRIS_PEBBLE)
				.withHitSound(IISounds.hitStone)
				.build()
		);
		registerOre("cobblestone", PenetrationHandler.builder(PenetrationHardness.ROCK, 1f, 200, PARTICLE_DEBRIS_PEBBLE)
				.withHitSound(IISounds.hitStone)
				.build()
		);
		registerOre("slabCobblestone", PenetrationHandler.builder(PenetrationHardness.ROCK, 1f, 200, PARTICLE_DEBRIS_PEBBLE)
				.withHitSound(IISounds.hitStone)
				.build()
		);
		registerOre("stairCobblestone", PenetrationHandler.builder(PenetrationHardness.ROCK, 1f, 200, PARTICLE_DEBRIS_PEBBLE)
				.withHitSound(IISounds.hitStone)
				.build()
		);
		registerOre("sandstone", PenetrationHandler.builder(PenetrationHardness.ROCK, 1f, 200, PARTICLE_DEBRIS_PEBBLE)
				.withHitSound(IISounds.hitStone)
				.build()
		);
		registerOre("slabSandstone", PenetrationHandler.builder(PenetrationHardness.ROCK, 1f, 200, PARTICLE_DEBRIS_PEBBLE)
				.withHitSound(IISounds.hitStone)
				.build()
		);
		registerOre("stairSandstone", PenetrationHandler.builder(PenetrationHardness.ROCK, 1f, 200, PARTICLE_DEBRIS_PEBBLE)
				.withHitSound(IISounds.hitStone)
				.build()
		);

		//ground
		registerMaterial(Material.ROCK, PenetrationHandler.builder(PenetrationHardness.ROCK, 1f, 150, PARTICLE_DEBRIS_PEBBLE)
				.withHitSound(IISounds.hitStone)
				.build()
		);
		registerMaterial(Material.GRASS, PenetrationHandler.builder(PenetrationHardness.GROUND, 1f, 150, PARTICLE_DEBRIS_PEBBLE)
				.withHitSound(IISounds.hitGrass)
				.build()
		);
		registerMaterial(Material.GROUND, PenetrationHandler.builder(PenetrationHardness.GROUND, 1f, 150, PARTICLE_DEBRIS_PEBBLE)
				.withHitSound(IISounds.hitDirt)
				.build()
		);
		registerMaterial(Material.SAND, PenetrationHandler.builder(PenetrationHardness.GROUND, 1f, 150, PARTICLE_DEBRIS_PEBBLE)
				.withHitSound(IISounds.hitSand)
				.build()
		);

		//wood
		registerOre("plankWood", PenetrationHandler.builder(PenetrationHardness.WOOD, 0.8f, 100, PARTICLE_DEBRIS_PLANK)
				.withHitSound(IISounds.hitWood)
				.build()
		);
		registerOre("stairWood", PenetrationHandler.builder(PenetrationHardness.WOOD, 0.8f, 100, PARTICLE_DEBRIS_PLANK)
				.withHitSound(IISounds.hitWood)
				.build()
		);
		registerOre("slabWood", PenetrationHandler.builder(PenetrationHardness.WOOD, 0.8f, 100, PARTICLE_DEBRIS_PLANK)
				.withHitSound(IISounds.hitWood)
				.build()
		);
		registerOre("plankTreatedWood", PenetrationHandler.builder(PenetrationHardness.WOOD, 0.8f, 100, PARTICLE_DEBRIS_PLANK)
				.withHitSound(IISounds.hitWood)
				.build()
		);
		registerOre("stairTreatedWood", PenetrationHandler.builder(PenetrationHardness.WOOD, 0.8f, 100, PARTICLE_DEBRIS_PLANK)
				.withHitSound(IISounds.hitWood)
				.build()
		);
		registerOre("slabTreatedWood", PenetrationHandler.builder(PenetrationHardness.WOOD, 0.8f, 100, PARTICLE_DEBRIS_PLANK)
				.withHitSound(IISounds.hitWood)
				.build()
		);
		registerOre("logWood", PenetrationHandler.builder(PenetrationHardness.WOOD, 1f, 250, PARTICLE_DEBRIS_BRICK)
				.withHitSound(IISounds.hitWood)
				.withFlammableVariant(state -> {
					if(state.getBlock()==IIContent.blockCharredLog)
						return null;

					IBlockState charred = IIContent.blockCharredLog.getDefaultState();
					if(state.getPropertyKeys().contains(BlockLog.LOG_AXIS))
						charred = charred.withProperty(BlockLog.LOG_AXIS, state.getValue(BlockLog.LOG_AXIS));
					return charred;
				})
				.build()
		);

		//Glass
		registerOre("paneGlass", PenetrationHandler.builder(PenetrationHardness.FRAGILE, 0.125f, 20, PARTICLE_DEBRIS_GLASS)
				.withImpactSound(SoundEvents.BLOCK_GLASS_BREAK)
				.build()
		);
		registerMaterial(Material.GLASS, PenetrationHandler.builder(PenetrationHardness.FRAGILE, 0.75f, 80, PARTICLE_DEBRIS_GLASS)
				.withImpactSound(SoundEvents.BLOCK_GLASS_BREAK)
				.build()
		);

		//Wool
		registerMaterial(new Material[]{Material.CARPET, Material.CLOTH},
				PenetrationHandler.builder(PenetrationHardness.FRAGILE, 1f, 50, PARTICLE_DEBRIS_CLOTH).withImpactSound(IISounds.impactFoliage).build()
		);

		//leaves
		registerMaterial(new Material[]{Material.LEAVES, Material.VINE},
				PenetrationHandler.builder(PenetrationHardness.FRAGILE, 0.5f, 300, PARTICLE_DEBRIS_BRANCH_LEAF)
						.withImpactSound(IISounds.impactFoliage)
						.build()
		);
		registerState(state -> state.getBlock()==Blocks.LEAVES&&state.getBlock().getMetaFromState(state)==2, //spruce leaves
				PenetrationHandler.builder(PenetrationHardness.FRAGILE, 0.5f, 300, PARTICLE_DEBRIS_BRANCH_NEEDLE)
						.withImpactSound(IISounds.impactFoliage)
						.build()
		);
		registerMaterial(new Material[]{Material.CACTUS},
				PenetrationHandler.builder(PenetrationHardness.FRAGILE, 0.8f, 100, PARTICLE_DEBRIS_BRANCH_CACTUS)
						.withImpactSound(IISounds.impactFoliage)
						.build()
		);

		//grass, crops, etc.
		registerState(state -> state.getMaterial()==Material.GRASS&&state.getBlock() instanceof IPlantable,
				PenetrationHandler.builder(PenetrationHardness.GROUND, 1f, 300, PARTICLE_DEBRIS_STRAW)
						.withHitSound(IISounds.hitGrass)
						.build()
		);
		registerMaterial(Material.GOURD, PenetrationHandler.builder(PenetrationHardness.FRAGILE, 1f, 150, PARTICLE_DEBRIS_STRAW)
				.withImpactSound(IISounds.impactFoliage)
				.build()
		);

		//EntityLivingBase
		REGISTERED_ENTITIES.put(entity -> entity instanceof EntityLivingBase,
				PenetrationHandler.builder(PenetrationHardness.FRAGILE, 1f, 0, PARTICLE_DEBRIS_FLESH)
						.withImpactSound(IISounds.impactFlesh)
						.build()
		);
	}

	//--- Registration ---//

	/**
	 * Registers or replaces the special damage handler for an entity class and its subclasses.
	 */
	public static void registerSpecialAmmoDamageHandler(Class<? extends Entity> entityClass, ISpecialAmmoDamageHandler handler)
	{
		SPECIAL_AMMO_DAMAGE_HANDLERS.put(Objects.requireNonNull(entityClass), Objects.requireNonNull(handler));
	}

	/**
	 * Registers a new penetration handler for a given BlockState
	 *
	 * @param check   BlockState check
	 * @param handler penetration handler
	 */
	public static void registerState(Predicate<IBlockState> check, IPenetrationHandler handler)
	{
		REGISTERED_BLOCKS.put(check, handler);
	}

	/**
	 * Registers a new penetration handler for a given Material
	 *
	 * @param check   Material check
	 * @param handler penetration handler
	 */
	public static void registerMaterial(Material check, IPenetrationHandler handler)
	{
		REGISTERED_MATERIALS.put(material -> material==check, handler);
	}

	/**
	 * Registers a new penetration handler for multiple Materials
	 *
	 * @param materials array of Materials to check
	 * @param handler   penetration handler
	 */
	public static void registerMaterial(Material[] materials, IPenetrationHandler handler)
	{
		final HashSet<Material> hashSet = new HashSet<>(Arrays.asList(materials));
		REGISTERED_MATERIALS.put(hashSet::contains, handler);
	}

	/**
	 * Registers a new penetration handler for a given OreDict entry
	 *
	 * @param oreName OreDict entry
	 * @param handler penetration handler
	 */
	public static void registerOre(String oreName, IPenetrationHandler handler)
	{
		registerState(iBlockState -> IIUtils.compareBlockstateOredict(iBlockState, oreName), handler);
	}

	public static void registerMetalMaterial(PenetrationHandlerMetal handler)
	{
		registerMetalMaterial(handler, true, true, true);
	}

	public static void registerMetalMaterial(PenetrationHandlerMetal handler, boolean hasSlab, boolean hasSheetMetal, boolean hasSheetmetalSlab)
	{
		REGISTERED_BLOCKS.put(iBlockState -> IIUtils.compareBlockstateOredict(iBlockState, "block"+IIStringUtil.toCamelCase(handler.getName(), false)), handler);
		if(hasSlab)
			REGISTERED_BLOCKS.put(iBlockState -> IIUtils.compareBlockstateOredict(iBlockState, "slab"+IIStringUtil.toCamelCase(handler.getName(), false)), handler);
		if(hasSheetMetal)
			REGISTERED_BLOCKS.put(iBlockState -> IIUtils.compareBlockstateOredict(iBlockState, "blockSheetmetal"+IIStringUtil.toCamelCase(handler.getName(), false)), handler);
		if(hasSheetmetalSlab)
			REGISTERED_BLOCKS.put(iBlockState -> IIUtils.compareBlockstateOredict(iBlockState, "slabSheetmetal"+IIStringUtil.toCamelCase(handler.getName(), false)), handler);

	}

	public static void batchRegisterHandler(IPenetrationHandler handler, Block... blocks)
	{
		for(Block b : blocks)
			REGISTERED_BLOCKS.put(iBlockState -> iBlockState.getBlock()==b, handler);
	}

	//--- Getters ---//

	/**
	 * Checks if any entity class has a special ammunition damage handler.
	 */
	public static boolean hasSpecialAmmoDamageHandlers()
	{
		return !SPECIAL_AMMO_DAMAGE_HANDLERS.isEmpty();
	}

	/**
	 * Returns special entity hits in travel order along the full projectile segment.
	 */
	public static List<RayTraceResult> traceSpecialAmmoHits(EntityAmmoProjectile projectile, Vec3d start, Vec3d end,
															Set<Entity> ignored, Function<Entity, RayTraceResult> defaultTrace)
	{
		if(!hasSpecialAmmoDamageHandlers())
			return Collections.emptyList();

		World world = projectile.world;
		AxisAlignedBB path = new AxisAlignedBB(start, end);
		List<RayTraceResult> hits = new ArrayList<>();
		for(Entry<Class<? extends Entity>, ISpecialAmmoDamageHandler> entry : SPECIAL_AMMO_DAMAGE_HANDLERS.entrySet())
		{
			Class<? extends Entity> entityClass = entry.getKey();
			ISpecialAmmoDamageHandler handler = entry.getValue();
			for(Entity entity : world.getEntitiesWithinAABB(entityClass, path.grow(handler.getTraceExpansion(entityClass))))
			{
				if(entity.isDead||ignored.contains(entity)||getSpecialAmmoDamageHandler(entity)!=handler)
					continue;
				RayTraceResult hit = handler.trace(projectile, entity, start, end, defaultTrace.apply(entity));
				if(hit!=null&&hit.typeOfHit==RayTraceResult.Type.ENTITY)
					hits.add(hit);
			}
		}
		hits.sort(Comparator.comparingDouble(hit -> start.squareDistanceTo(hit.hitVec)));
		return hits;
	}

	/**
	 * Returns the handler for the most specific registered class, or null if no class matches.
	 */
	@Nullable
	public static ISpecialAmmoDamageHandler getSpecialAmmoDamageHandler(Entity entity)
	{
		for(Class<?> entityClass = entity.getClass(); entityClass!=null; entityClass = entityClass.getSuperclass())
		{
			ISpecialAmmoDamageHandler handler = SPECIAL_AMMO_DAMAGE_HANDLERS.get(entityClass);
			if(handler!=null)
				return handler;
		}
		return null;
	}

	public static IPenetrationHandler getPenetrationHandler(IBlockState state)
	{
		for(Entry<Predicate<IBlockState>, IPenetrationHandler> e : REGISTERED_BLOCKS.entrySet())
			if(e.getKey().test(state))
				return e.getValue();

		for(Entry<Predicate<Material>, IPenetrationHandler> e : REGISTERED_MATERIALS.entrySet())
			if(e.getKey().test(state.getMaterial()))
				return e.getValue();

		return DEFAULT;
	}

	public static IPenetrationHandler getPenetrationHandler(Entity entity)
	{
		for(Entry<Predicate<Entity>, IPenetrationHandler> e : REGISTERED_ENTITIES.entrySet())
			if(e.getKey().test(entity))
				return e.getValue();
		return DEFAULT;
	}

	/**
	 * Handles ammunition hits for entities with a custom damage system.
	 *
	 * @author Pabilo8 (pabilo@iiteam.net)
	 * @since 23.11.2026
	 */
	@FunctionalInterface
	public interface ISpecialAmmoDamageHandler
	{
		/**
		 * Returns the extra search distance for parts outside the entity bounding box.
		 */
		default double getTraceExpansion(Class<? extends Entity> entityClass)
		{
			return 0;
		}

		/**
		 * Applies the hit and returns true to stop the projectile trace.
		 */
		boolean handleDamage(EntityAmmoProjectile projectile, RayTraceResult hit);

		/**
		 * Returns a custom hit, the supplied default hit, or null to skip this entity.
		 */
		@Nullable
		default RayTraceResult trace(EntityAmmoProjectile projectile, Entity entity, Vec3d start, Vec3d end,
									 @Nullable RayTraceResult defaultHit)
		{
			return defaultHit;
		}
	}
}
