package pl.pabilo8.immersiveintelligence.api.ammo;

import blusunrize.immersiveengineering.common.IEContent;
import blusunrize.immersiveengineering.common.blocks.wooden.BlockTypes_WoodenDevice0;
import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.common.IPlantable;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.oredict.OreDictionary;
import pl.pabilo8.immersiveintelligence.api.ammo.enums.PenetrationHardness;
import pl.pabilo8.immersiveintelligence.api.ammo.penetration.*;
import pl.pabilo8.immersiveintelligence.api.ammo.utils.PenetrationCache;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Weapons.AtomicExplosion;
import pl.pabilo8.immersiveintelligence.common.IIContent;
import pl.pabilo8.immersiveintelligence.common.IISounds;
import pl.pabilo8.immersiveintelligence.common.IIUtils;
import pl.pabilo8.immersiveintelligence.common.block.simple.BlockIIConcreteDecoration.ConcreteDecorations;
import pl.pabilo8.immersiveintelligence.common.block.simple.BlockIIScorched.ScorchedType;
import pl.pabilo8.immersiveintelligence.common.block.simple.BlockIIScorchedPanel.PanelType;
import pl.pabilo8.immersiveintelligence.common.block.simple.BlockIIScorchedSlab.SlabType;
import pl.pabilo8.immersiveintelligence.common.entity.ammo.types.EntityAmmoProjectile;
import pl.pabilo8.immersiveintelligence.common.util.IIStringUtil;
import pl.pabilo8.immersiveintelligence.common.util.sound.AdvancedSounds.HitSound;

import javax.annotation.Nullable;
import java.util.*;
import java.util.Map.Entry;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Registers penetration properties and special ammunition damage handlers.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @updated 28.12.2026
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
	private static final Map<IBlockState, IPenetrationHandler> ORE_BLOCKS = new IdentityHashMap<>();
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
		PenetrationHandler bricks = PenetrationHandler.builder(PenetrationHardness.BRICKS, 1f, 250, PARTICLE_DEBRIS_BRICK)
				.withHitSound(IISounds.hitStone)
				.withFlammableVariant(state -> IIContent.blockScorched.getStateFromMeta(ScorchedType.BRICKS.getMeta()))
				.build();
		batchRegisterHandler(bricks, Blocks.BRICK_BLOCK, Blocks.STONEBRICK);
		IPenetrationHandler brickSlab = bricks.toBuilder().withFlammableVariant(state -> scorchedSlab(state, SlabType.BRICKS)).build();
		batchRegisterHandler(brickSlab, Blocks.BRICK_STAIRS, Blocks.STONE_BRICK_STAIRS);
		registerState(state -> state.getBlock() instanceof BlockStoneSlab&&
				(state.getValue(BlockStoneSlab.VARIANT)==BlockStoneSlab.EnumType.BRICK||
						state.getValue(BlockStoneSlab.VARIANT)==BlockStoneSlab.EnumType.SMOOTHBRICK), brickSlab);
		PenetrationHandler stone = PenetrationHandler.builder(PenetrationHardness.ROCK, 1f, 200, PARTICLE_DEBRIS_PEBBLE)
				.withHitSound(IISounds.hitStone)
				.withFlammableVariant(state -> IIContent.blockScorched.getStateFromMeta(ScorchedType.STONE.getMeta()))
				.build();
		registerOre("stone", stone);
		registerState(state -> state.getBlock()==Blocks.STONE||state.getBlock()==Blocks.HARDENED_CLAY||
				state.getBlock()==Blocks.STAINED_HARDENED_CLAY||state.getBlock() instanceof BlockGlazedTerracotta, stone);
		IPenetrationHandler stoneSlab = stone.toBuilder().withFlammableVariant(state -> scorchedSlab(state, SlabType.STONE)).build();
		registerState(state -> state.getBlock() instanceof BlockStoneSlab&&state.getValue(BlockStoneSlab.VARIANT)==BlockStoneSlab.EnumType.STONE, stoneSlab);
		registerOre("slabStone", stoneSlab);
		registerOre("stairStone", stoneSlab);
		PenetrationHandler cobblestone = PenetrationHandler.builder(PenetrationHardness.ROCK, 1f, 200, PARTICLE_DEBRIS_PEBBLE)
				.withHitSound(IISounds.hitStone)
				.withFlammableVariant(state -> IIContent.blockScorched.getStateFromMeta(
						state.getBlock()==IIContent.blockScorched?ScorchedType.COBBLESTONE_DARK.getMeta(): ScorchedType.COBBLESTONE.getMeta()))
				.build();
		registerOre("cobblestone", cobblestone);
		batchRegisterHandler(cobblestone, Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE);
		registerState(state -> state.getBlock()==IIContent.blockScorched&&state.getValue(IIContent.blockScorched.property)==ScorchedType.COBBLESTONE, cobblestone);
		IPenetrationHandler cobbleSlab = cobblestone.toBuilder().withFlammableVariant(state -> scorchedSlab(state, SlabType.COBBLESTONE)).build();
		batchRegisterHandler(cobbleSlab, Blocks.STONE_STAIRS);
		registerState(state -> state.getBlock() instanceof BlockStoneSlab&&state.getValue(BlockStoneSlab.VARIANT)==BlockStoneSlab.EnumType.COBBLESTONE, cobbleSlab);
		registerOre("slabCobblestone", cobbleSlab);
		registerOre("stairCobblestone", cobbleSlab);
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
		batchRegisterHandler(scorchedSoil(IISounds.hitGrass), Blocks.GRASS, Blocks.GRASS_PATH, Blocks.MYCELIUM);
		registerState(state -> state.getBlock()==Blocks.DIRT||state.getBlock()==Blocks.FARMLAND||
				(state.getBlock()==IIContent.blockScorched&&(state.getValue(IIContent.blockScorched.property)==ScorchedType.DIRT||
						state.getValue(IIContent.blockScorched.property)==ScorchedType.GRASS)), scorchedSoil(IISounds.hitDirt));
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
				.withFlammableVariant(state -> state.getBlock()==Blocks.SAND||state.getBlock()==Blocks.GRAVEL?
						IIContent.blockScorched.getStateFromMeta(ScorchedType.SILT.getMeta()): null)
				.build()
		);

		//wood
		IPenetrationHandler planks = scorchedWood(ScorchedType.PLANKS);
		registerOre("plankWood", planks);
		registerOre("plankTreatedWood", planks);
		registerOre("scaffoldingTreatedWood", scorchedWood(ScorchedType.SCAFFOLDING));
		registerState(state -> state.getBlock()==IEContent.blockWoodenDevice0&&state.getValue(IEContent.blockWoodenDevice0.property)==BlockTypes_WoodenDevice0.CRATE,
				scorchedWood(ScorchedType.CRATE));
		registerState(state -> state.getBlock()==IEContent.blockWoodenDevice0&&state.getValue(IEContent.blockWoodenDevice0.property)==BlockTypes_WoodenDevice0.BARREL,
				scorchedWood(ScorchedType.BARREL));
		batchRegisterHandler(new PenetrationHandler(PenetrationHardness.WOOD, 0.8f, 100, PARTICLE_DEBRIS_PLANK, IISounds.hitWood, state -> {
			EnumFacing facing = state.getValue(BlockDoor.FACING);
			if(state.getValue(BlockDoor.OPEN))
				facing = state.getValue(BlockDoor.HINGE)==BlockDoor.EnumHingePosition.LEFT?facing.rotateY(): facing.rotateYCCW();
			return scorchedPanel(state.getValue(BlockDoor.HALF)==BlockDoor.EnumDoorHalf.LOWER?PanelType.DOOR_BOTTOM: PanelType.DOOR_TOP, facing);
		})
		{
			@Override
			public boolean placeBurntBlock(World world, BlockPos pos, IBlockState burnt, int flags)
			{
				IBlockState state = world.getBlockState(pos);
				BlockPos other = state.getValue(BlockDoor.HALF)==BlockDoor.EnumDoorHalf.LOWER?pos.up(): pos.down();
				IBlockState otherState = world.getBlockState(other);
				if(otherState.getBlock()!=state.getBlock()||otherState.getValue(BlockDoor.HALF)==state.getValue(BlockDoor.HALF))
					return false;

				// Replace both halves before the door checks its neighbours.
				IBlockState otherBurnt = getFlammableVariant(otherState.getActualState(world, other));
				if(otherBurnt==null||!world.setBlockState(other, otherBurnt, 2))
					return false;
				PenetrationCache.clearBlockCaches(new DamageBlockPos(other, world, getIntegrity()));
				EnumFacing facing = otherBurnt.getValue(BlockHorizontal.FACING);
				boolean changed = world.setBlockState(pos, burnt.withProperty(BlockHorizontal.FACING, facing), flags);
				world.notifyNeighborsOfStateChange(other, otherState.getBlock(), false);
				return changed;
			}
		}, Blocks.OAK_DOOR, Blocks.SPRUCE_DOOR, Blocks.BIRCH_DOOR, Blocks.JUNGLE_DOOR, Blocks.ACACIA_DOOR, Blocks.DARK_OAK_DOOR);
		batchRegisterHandler(scorchedWood(state -> {
			if(state.getValue(BlockTrapDoor.OPEN))
				return scorchedPanel(PanelType.TRAPDOOR, state.getValue(BlockTrapDoor.FACING));
			return IIContent.blockScorched.getStateFromMeta(state.getValue(BlockTrapDoor.HALF)==BlockTrapDoor.DoorHalf.TOP?
					ScorchedType.TRAPDOOR_TOP.getMeta(): ScorchedType.TRAPDOOR_BOTTOM.getMeta());
		}), Blocks.TRAPDOOR);
		batchRegisterHandler(scorchedWood(state -> scorchedPanel(PanelType.LADDER, state.getValue(BlockHorizontal.FACING))), Blocks.LADDER);
		batchRegisterHandler(PenetrationHandler.builder(PenetrationHardness.IRON, 0.5f, 100, PARTICLE_DEBRIS_MECHANICAL)
				.withFlammableVariant(state -> switch(state.getValue(((BlockRailBase)state.getBlock()).getShapeProperty()))
				{
					case EAST_WEST, ASCENDING_EAST, ASCENDING_WEST -> IIContent.blockScorched.getStateFromMeta(ScorchedType.RAIL_EW.getMeta());
					default -> IIContent.blockScorched.getStateFromMeta(ScorchedType.RAIL_NS.getMeta());
				})
				.build(), Blocks.RAIL, Blocks.GOLDEN_RAIL, Blocks.ACTIVATOR_RAIL, Blocks.DETECTOR_RAIL);
		IPenetrationHandler woodenSlab = scorchedWood(state -> scorchedSlab(state, SlabType.PLANKS));
		batchRegisterHandler(woodenSlab, Blocks.WOODEN_SLAB, Blocks.DOUBLE_WOODEN_SLAB, Blocks.OAK_STAIRS, Blocks.SPRUCE_STAIRS,
				Blocks.BIRCH_STAIRS, Blocks.JUNGLE_STAIRS, Blocks.ACACIA_STAIRS, Blocks.DARK_OAK_STAIRS);
		registerState(state -> state.getBlock() instanceof BlockStoneSlab&&state.getValue(BlockStoneSlab.VARIANT)==BlockStoneSlab.EnumType.WOOD, woodenSlab);
		registerOre("stairWood", woodenSlab);
		registerOre("slabWood", woodenSlab);
		registerOre("stairTreatedWood", woodenSlab);
		registerOre("slabTreatedWood", woodenSlab);
		IPenetrationHandler logs = new PenetrationHandler(PenetrationHardness.WOOD, 1f, 250, PARTICLE_DEBRIS_BRICK, IISounds.hitWood, state -> {
			if(state.getBlock()==IIContent.blockCharredLog)
				return Blocks.AIR.getDefaultState();

			IBlockState charred = IIContent.blockCharredLog.getDefaultState();
			return state.getPropertyKeys().contains(BlockLog.LOG_AXIS)?charred.withProperty(BlockLog.LOG_AXIS, state.getValue(BlockLog.LOG_AXIS)): charred;
		})
		{
			@Override
			public IBlockState getFlammableVariant(IBlockState state, int temperature)
			{
				if(state.getBlock()==IIContent.blockCharredLog)
					return temperature > 0&&temperature >= AtomicExplosion.innerTemperature?getFlammableVariant(state): null;
				return super.getFlammableVariant(state, temperature);
			}
		};
		registerOre("logWood", logs);
		registerState(state -> state.getMaterial()==Material.WOOD&&state.getPropertyKeys().contains(BlockLog.LOG_AXIS), logs);

		IPenetrationHandler wood = scorchedWood(state -> Blocks.AIR.getDefaultState());
		registerState(state -> state.getMaterial()==Material.WOOD&&
				(state.getBlock() instanceof BlockFence||state.getBlock() instanceof BlockFenceGate), wood);
		batchRegisterHandler(wood, Blocks.BOOKSHELF, Blocks.CRAFTING_TABLE, Blocks.WOODEN_BUTTON, Blocks.WOODEN_PRESSURE_PLATE,
				Blocks.STANDING_SIGN, Blocks.WALL_SIGN, Blocks.STANDING_BANNER, Blocks.WALL_BANNER);

		//Glass
		registerOre("paneGlass", PenetrationHandler.builder(PenetrationHardness.FRAGILE, 0.125f, 20, PARTICLE_DEBRIS_GLASS)
				.withImpactSound(SoundEvents.BLOCK_GLASS_BREAK)
				.build()
		);
		registerMaterial(Material.GLASS, PenetrationHandler.builder(PenetrationHardness.FRAGILE, 0.75f, 80, PARTICLE_DEBRIS_GLASS)
				.withImpactSound(SoundEvents.BLOCK_GLASS_BREAK)
				.build()
		);

		//Cloth and cobwebs
		registerMaterial(new Material[]{Material.CARPET, Material.CLOTH, Material.WEB},
				PenetrationHandler.builder(PenetrationHardness.FRAGILE, 1f, 50, PARTICLE_DEBRIS_CLOTH)
						.withImpactSound(IISounds.impactFoliage)
						.withFlammableVariant(state -> Blocks.AIR.getDefaultState())
						.build()
		);

		//Includes tall grass, saplings, flowers, crops, small mushrooms and vines.
		IPenetrationHandler foliage = PenetrationHandler.builder(PenetrationHardness.FRAGILE, 0.5f, 300, PARTICLE_DEBRIS_BRANCH_LEAF)
				.withImpactSound(IISounds.impactFoliage)
				.withFlammableVariant(state -> Blocks.AIR.getDefaultState())
				.build();
		registerMaterial(new Material[]{Material.LEAVES, Material.VINE, Material.PLANTS}, foliage);
		registerState(state -> state.getMaterial()==Material.GRASS&&state.getBlock() instanceof IPlantable, foliage);
		registerState(state -> state.getBlock()==Blocks.LEAVES&&state.getBlock().getMetaFromState(state)==2, //spruce leaves
				PenetrationHandler.builder(PenetrationHardness.FRAGILE, 0.5f, 300, PARTICLE_DEBRIS_BRANCH_NEEDLE)
						.withImpactSound(IISounds.impactFoliage)
						.withFlammableVariant(state -> Blocks.AIR.getDefaultState())
						.build()
		);
		registerMaterial(Material.CACTUS,
				PenetrationHandler.builder(PenetrationHardness.FRAGILE, 0.8f, 100, PARTICLE_DEBRIS_BRANCH_CACTUS)
						.withImpactSound(IISounds.impactFoliage)
						.withFlammableVariant(state -> Blocks.AIR.getDefaultState())
						.build()
		);

		//Gourds and other organic blocks
		IPenetrationHandler organic = PenetrationHandler.builder(PenetrationHardness.FRAGILE, 1f, 150, PARTICLE_DEBRIS_STRAW)
				.withImpactSound(IISounds.impactFoliage)
				.withFlammableVariant(state -> Blocks.AIR.getDefaultState())
				.build();
		registerMaterial(Material.GOURD, organic);
		batchRegisterHandler(organic, Blocks.HAY_BLOCK, Blocks.NETHER_WART_BLOCK, Blocks.BROWN_MUSHROOM_BLOCK,
				Blocks.RED_MUSHROOM_BLOCK, Blocks.CAKE, Blocks.SPONGE, Blocks.COAL_BLOCK, Blocks.TNT);

		// Index ore states once. Explicit block handlers take priority over the ore fallback.
		IPenetrationHandler ore = stone.toBuilder()
				.withFlammableVariant(state -> IIContent.blockScorched.getStateFromMeta(ScorchedType.SILT.getMeta()))
				.build();
		for(String name : OreDictionary.getOreNames())
		{
			if(!name.startsWith("ore")||name.length() < 4||!Character.isUpperCase(name.charAt(3)))
				continue;
			for(ItemStack stack : OreDictionary.getOres(name))
				if(stack.getItem() instanceof ItemBlock item)
				{
					Block block = item.getBlock();
					for(IBlockState state : block.getBlockState().getValidStates())
						if(stack.getItemDamage()==OreDictionary.WILDCARD_VALUE||block.getMetaFromState(state)==stack.getItemDamage())
							ORE_BLOCKS.put(state, ore);
				}
		}
		ORE_BLOCKS.put(Blocks.LIT_REDSTONE_ORE.getDefaultState(), ore);

		//EntityLivingBase
		REGISTERED_ENTITIES.put(entity -> entity instanceof EntityLivingBase,
				PenetrationHandler.builder(PenetrationHardness.FRAGILE, 1f, 0, PARTICLE_DEBRIS_FLESH)
						.withImpactSound(IISounds.impactFlesh)
						.build()
		);
	}

	private static IBlockState scorchedSlab(IBlockState state, SlabType type)
	{
		if(state.getBlock() instanceof BlockSlab slab&&slab.isDouble())
			return IIContent.blockScorched.getStateFromMeta(type.fullBlock.getMeta());
		boolean top = (state.getPropertyKeys().contains(BlockSlab.HALF)&&state.getValue(BlockSlab.HALF)==BlockSlab.EnumBlockHalf.TOP)||
				(state.getPropertyKeys().contains(BlockStairs.HALF)&&state.getValue(BlockStairs.HALF)==BlockStairs.EnumHalf.TOP);
		return IIContent.blockScorchedSlab.getStateFromMeta(type.getMeta())
				.withProperty(BlockSlab.HALF, top?BlockSlab.EnumBlockHalf.TOP: BlockSlab.EnumBlockHalf.BOTTOM);
	}

	private static IPenetrationHandler scorchedSoil(HitSound sound)
	{
		return new PenetrationHandler(PenetrationHardness.GROUND, 1f, 150, PARTICLE_DEBRIS_PEBBLE, sound, state -> {
			boolean dark = state.getBlock()==IIContent.blockScorched&&state.getValue(IIContent.blockScorched.property)==ScorchedType.DIRT;
			return IIContent.blockScorched.getStateFromMeta(dark?ScorchedType.DIRT_DARK.getMeta(): ScorchedType.DIRT.getMeta());
		})
		{
			@Override
			public IBlockState getFlammableVariant(IBlockState state, int temperature)
			{
				IBlockState burnt = super.getFlammableVariant(state, temperature);
				if(burnt==null&&temperature >= 700&&state.getBlock()!=IIContent.blockScorched)
					return IIContent.blockScorched.getStateFromMeta(ScorchedType.GRASS.getMeta());
				return burnt;
			}
		};
	}

	private static IBlockState scorchedPanel(PanelType type, EnumFacing facing)
	{
		return IIContent.blockScorchedPanel.getDefaultState().withProperty(IIContent.blockScorchedPanel.property, type).withProperty(BlockHorizontal.FACING, facing);
	}

	private static IPenetrationHandler scorchedWood(ScorchedType type)
	{
		IBlockState burnt = IIContent.blockScorched.getStateFromMeta(type.getMeta());
		return scorchedWood(state -> burnt);
	}

	private static IPenetrationHandler scorchedWood(Function<IBlockState, IBlockState> variant)
	{
		return PenetrationHandler.builder(PenetrationHardness.WOOD, 0.8f, 100, PARTICLE_DEBRIS_PLANK)
				.withHitSound(IISounds.hitWood)
				.withFlammableVariant(variant)
				.build();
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
		AxisAlignedBB path = new AxisAlignedBB(start.x, start.y, start.z, end.x, end.y, end.z);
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

		IPenetrationHandler ore = ORE_BLOCKS.get(state);
		if(ore!=null)
			return ore;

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
