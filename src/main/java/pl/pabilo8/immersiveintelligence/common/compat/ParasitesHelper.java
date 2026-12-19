package pl.pabilo8.immersiveintelligence.common.compat;

import com.dhanantry.scapeandrunparasites.block.BlockInfestedOre;
import com.dhanantry.scapeandrunparasites.init.SRPBlocks;
import com.dhanantry.scapeandrunparasites.util.SRPCreatureType;
import com.dhanantry.scapeandrunparasites.util.config.SRPConfig;
import com.dhanantry.scapeandrunparasites.world.biome.BiomeParasiteBase;
import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import pl.pabilo8.immersiveintelligence.api.DecontaminatorHandler;
import pl.pabilo8.immersiveintelligence.common.CommonProxy;
import pl.pabilo8.immersiveintelligence.common.IIContent;
import pl.pabilo8.immersiveintelligence.common.IIUtils;
import pl.pabilo8.immersiveintelligence.common.util.IIColor;
import pl.pabilo8.immersiveintelligence.common.util.block.BlockIIFluid;

import java.util.*;

/**
 * @author Pabilo8 (pabilo@iiteam.net)
 * @ii-approved 0.3.1
 * @updated 17.12.2026
 * @since 19.09.2026
 */
public class ParasitesHelper extends IICompatModule
{
	@Override
	public String getName()
	{
		return "Scape and Run: Parasites";
	}

	@Override
	public void preInit()
	{
		IIContent.fluidPurifyingAgent = CommonProxy.makeFluid("purifying_agent", IIColor.fromHex("b8e3ae"), false, 1000, 1000);
		IIContent.blockFluidPurifyingAgent = new BlockIIFluid("purifying_agent", IIContent.fluidPurifyingAgent, Material.WATER);
	}

	@Override
	public void registerRecipes()
	{
		Map<Block, Block> replacements = new HashMap<>();
		replacements.put(SRPBlocks.InfestRemain, Blocks.AIR);
		replacements.put(SRPBlocks.InfestedStain, Blocks.DIRT);
		replacements.put(SRPBlocks.ParasiteStain, Blocks.DIRT);
		replacements.put(SRPBlocks.InfestedRubble, Blocks.STONE);
		replacements.put(SRPBlocks.ParasiteRubble, Blocks.STONE);
		replacements.put(SRPBlocks.InfestedCobblestone, Blocks.COBBLESTONE);
		replacements.put(SRPBlocks.InfestedStoneBricks, Blocks.STONEBRICK);
		replacements.put(SRPBlocks.PolishedInfestedStone, Blocks.STONE);
		replacements.put(SRPBlocks.InfestedTerracotta, Blocks.HARDENED_CLAY);
		replacements.put(SRPBlocks.InfestedSand, Blocks.SAND);
		replacements.put(SRPBlocks.InfestedSandstone, Blocks.SANDSTONE);
		replacements.put(SRPBlocks.InfestedSandstoneChiseled, Blocks.SANDSTONE);
		replacements.put(SRPBlocks.InfestedSandstoneCut, Blocks.SANDSTONE);
		replacements.put(SRPBlocks.InfestedTrunk, Blocks.LOG);
		replacements.put(SRPBlocks.ParasiteTrunk, Blocks.LOG);
		replacements.put(SRPBlocks.InfestedLeaves, Blocks.LEAVES);
		replacements.put(SRPBlocks.InfestedLeavesFast, Blocks.LEAVES);
		replacements.put(SRPBlocks.InfestedBush, Blocks.TALLGRASS);
		replacements.put(SRPBlocks.InfestedPlanks, Blocks.PLANKS);
		replacements.put(SRPBlocks.InfestedGlass, Blocks.GLASS);
		replacements.put(SRPBlocks.INFESTED_GLASS_PANE, Blocks.GLASS_PANE);
		replacements.put(SRPBlocks.InfestedWorkbench, Blocks.CRAFTING_TABLE);
		replacements.put(SRPBlocks.InfestedBookshelf, Blocks.BOOKSHELF);
		replacements.put(SRPBlocks.InfestedFence, Blocks.OAK_FENCE);
		replacements.put(SRPBlocks.InfestedLadder, Blocks.LADDER);
		replacements.put(SRPBlocks.InfestedButton, Blocks.WOODEN_BUTTON);
		replacements.put(SRPBlocks.InfestedRubbleWall, Blocks.COBBLESTONE_WALL);
		replacements.put(SRPBlocks.InfestedStoneStairs, Blocks.STONE_STAIRS);
		replacements.put(SRPBlocks.InfestedPolishedStoneBricksStairs, Blocks.STONE_BRICK_STAIRS);
		replacements.put(SRPBlocks.InfestedPlankSlab, Blocks.WOODEN_SLAB);
		replacements.put(SRPBlocks.InfestedPlankSlabDouble, Blocks.DOUBLE_WOODEN_SLAB);
		replacements.put(SRPBlocks.InfestedStoneSlab, Blocks.STONE_SLAB);
		replacements.put(SRPBlocks.InfestedStoneSlabDouble, Blocks.DOUBLE_STONE_SLAB);
		replacements.put(SRPBlocks.InfestedCobblestoneSlab, Blocks.STONE_SLAB);
		replacements.put(SRPBlocks.InfestedCobblestoneSlabDouble, Blocks.DOUBLE_STONE_SLAB);
		replacements.put(SRPBlocks.InfestedStoneBrickSlab, Blocks.STONE_SLAB);
		replacements.put(SRPBlocks.InfestedStoneBrickSlabDouble, Blocks.DOUBLE_STONE_SLAB);
		replacements.put(SRPBlocks.InfestedSandstoneSlab, Blocks.STONE_SLAB);
		replacements.put(SRPBlocks.InfestedSandstoneSlabDouble, Blocks.DOUBLE_STONE_SLAB);
		replacements.put(SRPBlocks.InfestedPressurePlate, Blocks.WOODEN_PRESSURE_PLATE);
		replacements.put(SRPBlocks.InfestedPlanksStairs, Blocks.OAK_STAIRS);
		replacements.put(SRPBlocks.InfestedSandstoneStairs, Blocks.SANDSTONE_STAIRS);
		replacements.put(SRPBlocks.InfestedStoneBricksStairs, Blocks.STONE_BRICK_STAIRS);
		replacements.put(SRPBlocks.BloodyIce, Blocks.ICE);
		replacements.put(SRPBlocks.AssimilatedPumpkin, Blocks.PUMPKIN);
		replacements.put(SRPBlocks.AssimilatedJackOLantern, Blocks.LIT_PUMPKIN);
		replacements.put(SRPBlocks.AssimilatedSugarCane, Blocks.REEDS);
		replacements.put(SRPBlocks.ParasiteCactus, Blocks.CACTUS);

		//Register parasite purification
		DecontaminatorHandler.register(IIContent.fluidPurifyingAgent.getName(), new DecontaminatorHandler.Treatment()
		{
			@Override
			public boolean matches(World world, BlockPos pos, IBlockState state)
			{
				return state.getBlock()==SRPBlocks.InfestedOre||replacements.containsKey(state.getBlock())
						||world.getBiome(pos) instanceof BiomeParasiteBase
						||!parasites(world, pos).isEmpty();
			}

			@Override
			public boolean apply(WorldServer world, BlockPos pos, IBlockState state, int dose)
			{
				//Restore the biome
				boolean restored = world.getBiome(pos) instanceof BiomeParasiteBase;
				if(restored)
					IIUtils.restoreBiome(world, pos, BiomeParasiteBase.class::isInstance);

				//Replace infested blocks
				Block replacement = replacements.get(state.getBlock());
				if(state.getBlock()==SRPBlocks.InfestedOre)
					replacement = switch(state.getValue(BlockInfestedOre.VARIANT))
					{
						case CO -> Blocks.COAL_ORE;
						case DIA -> Blocks.DIAMOND_ORE;
						case EME -> Blocks.EMERALD_ORE;
						case GOL -> Blocks.GOLD_ORE;
						case IRO -> Blocks.IRON_ORE;
						case LAP -> Blocks.LAPIS_ORE;
						case RED -> Blocks.REDSTONE_ORE;
						default -> Blocks.STONE;
					};
				if(replacement!=null)
					restored |= world.setBlockState(pos, restoredState(state, replacement), 3);

				//Kill nearby parasites
				List<Entity> victims = parasites(world, pos);
				victims.forEach(Entity::onKillCommand);
				return restored||!victims.isEmpty();
			}

			private List<Entity> parasites(World world, BlockPos pos)
			{
				return world.getEntitiesWithinAABB(Entity.class, new AxisAlignedBB(pos).expand(0, 2, 0),
						entity -> entity!=null&&!entity.isDead&&entity.isCreatureType(SRPCreatureType.PARASITE, false));
			}
		});
	}

	private static IBlockState restoredState(IBlockState state, Block replacement)
	{
		Block block = state.getBlock();
		IBlockState result = replacement.getDefaultState();
		if(block instanceof BlockStairs)
			return result.withProperty(BlockStairs.FACING, state.getValue(BlockStairs.FACING))
					.withProperty(BlockStairs.HALF, state.getValue(BlockStairs.HALF));
		if(block instanceof BlockRotatedPillar&&replacement==Blocks.LOG)
			return result.withProperty(BlockLog.LOG_AXIS, BlockLog.EnumAxis.fromFacingAxis(state.getValue(BlockRotatedPillar.AXIS)));
		if(block instanceof BlockButton)
			return result.withProperty(BlockButton.FACING, state.getValue(BlockButton.FACING));
		if(block instanceof BlockLadder)
			return result.withProperty(BlockLadder.FACING, state.getValue(BlockLadder.FACING));
		if(block==SRPBlocks.InfestedBush)
			return result.withProperty(BlockTallGrass.TYPE, BlockTallGrass.EnumType.GRASS);
		if(block==SRPBlocks.InfestedSandstoneChiseled)
			return result.withProperty(BlockSandStone.TYPE, BlockSandStone.EnumType.CHISELED);
		if(block==SRPBlocks.InfestedSandstoneCut)
			return result.withProperty(BlockSandStone.TYPE, BlockSandStone.EnumType.SMOOTH);
		if(block==SRPBlocks.InfestedCobblestoneSlab||block==SRPBlocks.InfestedCobblestoneSlabDouble)
			result = result.withProperty(BlockStoneSlab.VARIANT, BlockStoneSlab.EnumType.COBBLESTONE);
		if(block==SRPBlocks.InfestedStoneBrickSlab||block==SRPBlocks.InfestedStoneBrickSlabDouble)
			result = result.withProperty(BlockStoneSlab.VARIANT, BlockStoneSlab.EnumType.SMOOTHBRICK);
		if(block==SRPBlocks.InfestedSandstoneSlab||block==SRPBlocks.InfestedSandstoneSlabDouble)
			result = result.withProperty(BlockStoneSlab.VARIANT, BlockStoneSlab.EnumType.SAND);
		if(block instanceof BlockSlab&&result.getPropertyKeys().contains(BlockSlab.HALF)&&state.getPropertyKeys().contains(BlockSlab.HALF))
			result = result.withProperty(BlockSlab.HALF, state.getValue(BlockSlab.HALF));
		return result;
	}

	@Override
	public void init()
	{

	}

	@Override
	public void postInit()
	{

	}

	@Override
	@SuppressWarnings("DataFlowIssue")
	public void loadComplete()
	{
		super.loadComplete();
		this.configChanged("", false, false);
	}

	@Override
	public void configChanged(String configID, boolean requiresMcRestart, boolean worldRunning)
	{
		List<String> blockBlacklist = new ArrayList<>(Arrays.asList(SRPConfig.parasiteGriefingBlackList));
		blockBlacklist.add(IIContent.blockMetalMultiblock0.getRegistryName().toString());
		blockBlacklist.add(IIContent.blockMetalMultiblock1.getRegistryName().toString());
		blockBlacklist.add(IIContent.blockWoodenMultiblock.getRegistryName().toString());
		blockBlacklist.add(IIContent.blockFenceGateMultiblock.getRegistryName().toString());
		blockBlacklist.add(IIContent.blockMetalFortification.getRegistryName().toString());
		SRPConfig.parasiteGriefingBlackList = blockBlacklist.toArray(new String[0]);
	}
}
