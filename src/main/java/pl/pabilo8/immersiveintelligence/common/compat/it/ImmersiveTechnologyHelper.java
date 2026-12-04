package pl.pabilo8.immersiveintelligence.common.compat.it;

import mctmods.immersivetechnology.common.ITContent;
import mctmods.immersivetechnology.common.blocks.wooden.types.BlockType_WoodenCrate;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.common.util.EnumHelper;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidTankProperties;
import net.minecraftforge.fml.common.Optional;
import net.minecraftforge.fml.common.registry.EntityRegistry;
import pl.pabilo8.immersiveintelligence.ImmersiveIntelligence;
import pl.pabilo8.immersiveintelligence.api.ammo.PenetrationRegistry;
import pl.pabilo8.immersiveintelligence.api.ammo.enums.PenetrationHardness;
import pl.pabilo8.immersiveintelligence.api.ammo.penetration.PenetrationHandler;
import pl.pabilo8.immersiveintelligence.common.IIContent;
import pl.pabilo8.immersiveintelligence.common.IISounds;
import pl.pabilo8.immersiveintelligence.common.compat.IICompatModule;
import pl.pabilo8.immersiveintelligence.common.item.ItemIIMinecart.Minecarts;

import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;
import java.util.function.Supplier;

/**
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 27.07.2021
 */
public class ImmersiveTechnologyHelper extends IICompatModule
{

	public static final int BARREL_CREATIVE_META = 0;
	public static final int BARREL_OPEN_META = 1;
	public static final int BARREL_STEEL_META = 2;
	private static final ResourceLocation[] BARREL_NAMES = {
			new ResourceLocation("immersiveconvergence", "metal_barrel"),
			new ResourceLocation("immersivetech", "metal_barrel")
	};
	private static final Map<Integer, Integer> BARREL_CAPACITIES = new ConcurrentHashMap<>();

	public static Block getBarrelBlock()
	{
		for(ResourceLocation name : BARREL_NAMES)
		{
			Block block = Block.REGISTRY.getObject(name);
			if(block!=Blocks.AIR)
				return block;
		}
		return Blocks.AIR;
	}

	private static IBlockState getBarrelState(Block block, int meta)
	{
		if(block==Blocks.AIR)
			return null;
		for(IBlockState state : block.getBlockState().getValidStates())
			if(block.getMetaFromState(state)==meta)
				return state;
		return null;
	}

	public static boolean hasBarrelMeta(Block block, int meta)
	{
		return getBarrelState(block, meta)!=null;
	}

	public static ItemStack getBarrelStack(int meta)
	{
		Block block = getBarrelBlock();
		return hasBarrelMeta(block, meta)?new ItemStack(block, 1, meta): ItemStack.EMPTY;
	}

	public static int getBarrelCapacity(World world, int meta, int fallback)
	{
		return BARREL_CAPACITIES.computeIfAbsent(meta, m -> {
			Block block = getBarrelBlock();
			IBlockState state = getBarrelState(block, m);
			if(state==null||!block.hasTileEntity(state))
				return fallback;
			TileEntity tile = block.createTileEntity(world, state);
			if(tile==null)
				return fallback;
			IFluidHandler handler = tile.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, null);
			if(handler==null)
				return fallback;
			IFluidTankProperties[] properties = handler.getTankProperties();
			return properties.length > 0&&properties[0].getCapacity() > 0?properties[0].getCapacity(): fallback;
		});
	}

	public static void addMinecartToItem(String name, BiFunction<World, Vec3d, EntityMinecart> minecart, Supplier<ItemStack> stack)
	{
		EnumHelper.addEnum(Minecarts.class, name.toUpperCase(),
				new Class[]{BiFunction.class, Supplier.class},
				minecart, stack
		);
	}

	@Override
	public String getName()
	{
		return "ImmersiveTechnology";
	}

	@Override
	public void preInit()
	{
		addMinecarts();
	}

	private void addBlock(ArrayList<Block> blocks, ResourceLocation res)
	{
		Block block = Block.REGISTRY.getObject(res);
		if(block!=Blocks.AIR)
			blocks.add(block);
	}

	@Override
	public void registerRecipes()
	{

	}

	@Override
	public void init()
	{
		addEntities();
	}

	@Override
	public void postInit()
	{
		ArrayList<Block> blocks = new ArrayList<>();
		addBlock(blocks, new ResourceLocation("immersivetech", "metal_multiblock"));
		addBlock(blocks, new ResourceLocation("immersivetech", "metal_multiblock1"));
		addBlock(blocks, new ResourceLocation("immersiveconvergence", "metal_barrel"));
		addBlock(blocks, new ResourceLocation("immersivetech", "metal_barrel"));
		addBlock(blocks, new ResourceLocation("immersivetech", "metal_device"));
		addBlock(blocks, new ResourceLocation("immersivetech", "metal_trash"));


		PenetrationHandler steel = PenetrationHandler.builder(PenetrationHardness.STEEL,
						1.1f, 200, PenetrationRegistry.PARTICLE_DEBRIS_METAL)
				.withHitSound(IISounds.hitMetal)
				.withImpactParticle("debris/metal_hit")
				.withRicochetParticle("debris/metal_ricochet")
				.build();
		PenetrationRegistry.batchRegisterHandler(steel, blocks.toArray(new Block[0]));

		blocks.clear();
		addBlock(blocks, new ResourceLocation("immersivetech", "stone_multiblock"));
		addBlock(blocks, new ResourceLocation("immersivetech", "stone_decoration"));
		addBlock(blocks, new ResourceLocation("immersivetech", "stone_decoration_slab"));
		PenetrationRegistry.batchRegisterHandler(PenetrationHandler.builder(PenetrationHardness.CONCRETE)
						.withThickness(1f)
						.withIntegrity(150)
						.withDebrisParticle(PenetrationRegistry.PARTICLE_DEBRIS_BRICK)
						.withHitSound(IISounds.hitStone)
						.build(),
				blocks.toArray(new Block[0])
		);
	}

	@Optional.Method(modid = "immersivetech")
	private void addMinecarts()
	{
		addMinecartToItem("crate_creative", EntityMinecartCrateCreative::new,
				() -> new ItemStack(ITContent.blockWoodenCrate, 1, BlockType_WoodenCrate.CRATE.getMeta()));
		addMinecartToItem("barrel_creative", EntityMinecartBarrelCreative::new,
				() -> getBarrelStack(BARREL_CREATIVE_META));
		addMinecartToItem("steel_barrel", EntityMinecartBarrelSteelIT::new,
				() -> getBarrelStack(BARREL_STEEL_META));
		addMinecartToItem("open_barrel", EntityMinecartBarrelOpen::new,
				() -> getBarrelStack(BARREL_OPEN_META));
		IIContent.itemMinecart.updateValues(Minecarts.values());
	}

	@Optional.Method(modid = "immersivetech")
	private void addEntities()
	{
		//starts from 500
		EntityRegistry.registerModEntity(new ResourceLocation(ImmersiveIntelligence.MODID, "minecart_crate_creative"),
				EntityMinecartCrateCreative.class, "minecart_crate_creative", 500, ImmersiveIntelligence.INSTANCE, 64, 1,
				true);
		EntityRegistry.registerModEntity(new ResourceLocation(ImmersiveIntelligence.MODID, "minecart_barrel_creative"),
				EntityMinecartBarrelCreative.class, "minecart_barrel_creative", 501, ImmersiveIntelligence.INSTANCE, 64, 1,
				true);
		EntityRegistry.registerModEntity(new ResourceLocation(ImmersiveIntelligence.MODID, "minecart_steel_barrel"),
				EntityMinecartBarrelSteelIT.class, "minecart_steel_barrel", 502, ImmersiveIntelligence.INSTANCE, 64, 1,
				true);
		EntityRegistry.registerModEntity(new ResourceLocation(ImmersiveIntelligence.MODID, "minecart_open_barrel"),
				EntityMinecartBarrelOpen.class, "minecart_open_barrel", 503, ImmersiveIntelligence.INSTANCE, 64, 1,
				true);
	}
}
