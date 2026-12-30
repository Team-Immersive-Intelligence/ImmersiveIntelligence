package pl.pabilo8.immersiveintelligence.common.crafting;

import blusunrize.immersiveengineering.api.ApiUtils;
import blusunrize.immersiveengineering.api.IEApi;
import blusunrize.immersiveengineering.api.crafting.*;
import blusunrize.immersiveengineering.api.energy.wires.WireType;
import blusunrize.immersiveengineering.common.Config.IEConfig.Machines;
import blusunrize.immersiveengineering.common.IEContent;
import blusunrize.immersiveengineering.common.IERecipes;
import blusunrize.immersiveengineering.common.blocks.BlockTypes_MetalsAll;
import blusunrize.immersiveengineering.common.blocks.BlockTypes_MetalsIE;
import blusunrize.immersiveengineering.common.blocks.metal.*;
import blusunrize.immersiveengineering.common.blocks.stone.BlockTypes_StoneDecoration;
import blusunrize.immersiveengineering.common.blocks.wooden.BlockTypes_WoodenDevice0;
import blusunrize.immersiveengineering.common.crafting.RecipeRGBColouration;
import blusunrize.immersiveengineering.common.util.EnergyHelper;
import blusunrize.immersiveengineering.common.util.ItemNBTHelper;
import blusunrize.immersiveengineering.common.util.Utils;
import net.minecraft.block.Block;
import net.minecraft.block.BlockCrops;
import net.minecraft.block.BlockShulkerBox;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.DimensionType;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidHandlerItemStack;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.IForgeRegistryModifiable;
import pl.pabilo8.immersiveintelligence.ImmersiveIntelligence;
import pl.pabilo8.immersiveintelligence.api.DecontaminatorHandler;
import pl.pabilo8.immersiveintelligence.api.DecontaminatorHandler.Treatment;
import pl.pabilo8.immersiveintelligence.api.LogisticTag;
import pl.pabilo8.immersiveintelligence.api.PackerHandler;
import pl.pabilo8.immersiveintelligence.api.PackerHandler.CapacitorChargeHandler;
import pl.pabilo8.immersiveintelligence.api.ammo.AmmoRegistry;
import pl.pabilo8.immersiveintelligence.api.ammo.enums.CoreType;
import pl.pabilo8.immersiveintelligence.api.ammo.enums.FuseType;
import pl.pabilo8.immersiveintelligence.api.ammo.parts.AmmoCore;
import pl.pabilo8.immersiveintelligence.api.ammo.parts.IAmmoTypeItem;
import pl.pabilo8.immersiveintelligence.api.crafting.*;
import pl.pabilo8.immersiveintelligence.api.crafting.PrintingRecipe.PrintFunction;
import pl.pabilo8.immersiveintelligence.api.data.DataPacket;
import pl.pabilo8.immersiveintelligence.api.protection.protection.RadiationHandler;
import pl.pabilo8.immersiveintelligence.api.upgrade.Upgrade;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Machines.AtmosphericCondenser;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Machines.FlowBattery;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Machines.PrintingPress;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Machines.Sawmill;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Overrides;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Overrides.Chemthrower;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Overrides.Railgun;
import pl.pabilo8.immersiveintelligence.common.IIContent;
import pl.pabilo8.immersiveintelligence.common.IIUtils;
import pl.pabilo8.immersiveintelligence.common.block.data_device.BlockIIDataDevice.IIBlockTypes_Connector;
import pl.pabilo8.immersiveintelligence.common.block.metal_device.BlockIIMetalDecoration.IIBlockTypes_MetalDecoration;
import pl.pabilo8.immersiveintelligence.common.block.metal_device.BlockIIMetalDevice.IIBlockTypes_MetalDevice;
import pl.pabilo8.immersiveintelligence.common.block.mines.BlockIIMine.IIBlockTypes_Mine;
import pl.pabilo8.immersiveintelligence.common.block.simple.BlockIIConcreteDecoration.ConcreteDecorations;
import pl.pabilo8.immersiveintelligence.common.block.simple.BlockIIMetalBase.Metals;
import pl.pabilo8.immersiveintelligence.common.block.simple.BlockIIOre.Ores;
import pl.pabilo8.immersiveintelligence.common.block.simple.BlockIIPaintedTinSheetmetal.PaintedColors;
import pl.pabilo8.immersiveintelligence.common.block.simple.BlockIIScorched;
import pl.pabilo8.immersiveintelligence.common.block.simple.BlockIIScorched.ScorchedType;
import pl.pabilo8.immersiveintelligence.common.block.simple.BlockIIScorchedPanel.PanelType;
import pl.pabilo8.immersiveintelligence.common.block.simple.BlockIIScorchedSlab.SlabType;
import pl.pabilo8.immersiveintelligence.common.block.simple.BlockIISmallCrate.IIBlockTypes_SmallCrate;
import pl.pabilo8.immersiveintelligence.common.item.ItemIIMinecart.Minecarts;
import pl.pabilo8.immersiveintelligence.common.item.ItemIIPrintedPage.PageType;
import pl.pabilo8.immersiveintelligence.common.item.ItemIITracerPowder;
import pl.pabilo8.immersiveintelligence.common.item.ammo.ItemIIAmmoBase;
import pl.pabilo8.immersiveintelligence.common.item.ammo.ItemIIAmmoBase.AmmoParts;
import pl.pabilo8.immersiveintelligence.common.item.ammo.ItemIIAmmoCasing.Casing;
import pl.pabilo8.immersiveintelligence.common.item.ammo.ItemIIBulletMagazine.Magazines;
import pl.pabilo8.immersiveintelligence.common.item.crafting.ItemIIMaterial.Materials;
import pl.pabilo8.immersiveintelligence.common.item.crafting.ItemIIMetalPressMold.PressMolds;
import pl.pabilo8.immersiveintelligence.common.item.crafting.ItemIIPrecisionTool.PrecisionTools;
import pl.pabilo8.immersiveintelligence.common.item.crafting.ItemIIVulcanizerMold.VulcanizerMolds;
import pl.pabilo8.immersiveintelligence.common.item.crafting.material.ItemIIMaterialBoule.MaterialsBoule;
import pl.pabilo8.immersiveintelligence.common.item.crafting.material.ItemIIMaterialCatalyst.MaterialsCatalyst;
import pl.pabilo8.immersiveintelligence.common.item.crafting.material.ItemIIMaterialDust.MaterialsDust;
import pl.pabilo8.immersiveintelligence.common.item.crafting.material.ItemIIMaterialGem.MaterialsGem;
import pl.pabilo8.immersiveintelligence.common.item.crafting.material.ItemIIMaterialIngot.MaterialsIngot;
import pl.pabilo8.immersiveintelligence.common.item.crafting.material.ItemIIMaterialNugget.MaterialsNugget;
import pl.pabilo8.immersiveintelligence.common.item.crafting.material.ItemIIMaterialPlate.MaterialsPlate;
import pl.pabilo8.immersiveintelligence.common.item.crafting.material.ItemIIMaterialSpring.MaterialsSpring;
import pl.pabilo8.immersiveintelligence.common.item.data.ItemIIFunctionalCircuit.Circuits;
import pl.pabilo8.immersiveintelligence.common.item.data.ItemIIPunchtape;
import pl.pabilo8.immersiveintelligence.common.item.mechanical.ItemIIMotorGear.MotorGear;
import pl.pabilo8.immersiveintelligence.common.item.tools.backpack.ItemIIAdvancedPowerPack;
import pl.pabilo8.immersiveintelligence.common.util.IIColor;
import pl.pabilo8.immersiveintelligence.common.util.IIReference;
import pl.pabilo8.immersiveintelligence.common.util.item.ItemIIUpgradeableArmor;


import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Registers crafting and machine recipes.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @author Avalon (avalon@iiteam.net)
 * @updated 24.09.2026
 * @since 22.03.2020
 * @since 28.11.2024
 */
public class IIRecipes
{
	public static ItemStack BASIC_CIRCUIT;
	public static IngredientStack TOOL_HAMMER, TOOL_CUTTERS;
	public static IngredientStack AMMO_CASINGS;

	public static void doRecipes(IForgeRegistryModifiable<IRecipe> recipeRegistry)
	{
		recipeRegistry.remove(new ResourceLocation("immersiveengineering", "hammercrushing_Platinum"));
		IERecipes.hammerCrushingList.remove("Platinum");
		IERecipes.oreOutputSecondaries.put("Nickel", new Object[]{"dustPlatinumGroupResidue", .1f});
		for(ItemStack nickelOre : OreDictionary.getOres("oreNickel"))
			CrusherRecipe.removeRecipesForInput(nickelOre);
		ItemStack nickelDust = IEApi.getPreferredOreStack("dustNickel");
		nickelDust.setCount(2);
		IERecipes.addCrusherRecipe(nickelDust, "oreNickel", 6000,
				"dustPlatinumGroupResidue", .1f);

		//--- Setup Items ---//
		BASIC_CIRCUIT = new ItemStack(IEContent.itemMaterial, 1, 27);
		//Tools - include both IE and II variants for workbench recipes
		TOOL_HAMMER = new IngredientStack(Arrays.asList(
				new ItemStack(IEContent.itemTool, 1, 0),
				IIContent.itemHammer.getValidCraftingStack()
		));
		TOOL_CUTTERS = new IngredientStack(Arrays.asList(
				new ItemStack(IEContent.itemTool, 1, 1),
				IIContent.itemWirecutter.getValidCraftingStack()
		));

		//Used by ammo pouch
		AMMO_CASINGS = new IngredientStack(AmmoRegistry.getAllAmmoItems()
				.stream()
				.map(iAmmo -> iAmmo.getCasingStack(1))
				.collect(Collectors.toList())
		);

		//--- Replace Recipes ---//
		replaceRecipe(recipeRegistry, Overrides.changeRevolverProduction, "material/gunpart_drum");
		replaceRecipe(recipeRegistry, Overrides.changeRevolverProduction, "material/gunpart_hammer");
		replaceRecipe(recipeRegistry, Overrides.changeRevolverProduction, "toolupgrades/railgun_scope", "materials/gunparts/precision_scope");
		replaceRecipe(recipeRegistry, Overrides.changeRevolverProduction, "tool/revolver");
		replaceRecipe(recipeRegistry, Railgun.changeRailgunProduction, "tool/railgun");
		replaceRecipe(recipeRegistry, Chemthrower.changeChemthrowerProduction, "tool/chemthrower");

		//--- Add Recipes ---//
		addMinecartRecipes(recipeRegistry);
		addSmallCrateRecipes(recipeRegistry);

		addMetalPressRecipes();
		addBulletPressRecipes();
		addFillerRecipes();
		ProjectileWorkshopRecipe.registerCoreRecipes();

		addSiliconProcessingRecipes();
		addCircuitRecipes();
		addDataProgrammingRecipes();
		addPrintingRecipes();

		addFunctionalCircuits();
		addSpringRecipes();
		addHandWeaponRecipes(recipeRegistry);
		addMiscIERecipes();

		addWoodTableSawRecipes();
		addRotaryPowerRecipes();
		addUpgradeRecipes();

		addRDXProductionRecipes();

		addConcreteRecipes();
		addChemicalBathCleaningRecipes();

		addColoringRecipes(recipeRegistry);
		addChemicalPainterRecipes();

		addPackerHandling();

		addDecontaminatorRecipes();
		addElectrolyzerRecipes();
		addFlowBatteryRecipes();
		addAtmosphericCondenserRecipes();

		new SmallChemicalReactorRecipe(new FluidStack(IIContent.gasOxygen, 1000), null,
				new IngredientStack("dustSulfur"), null, new FluidStack(IIContent.gasSulfurDioxide, 1000),
				ItemStack.EMPTY, 1600, 100);

		new SmallChemicalReactorRecipe(new FluidStack(IIContent.gasSulfurDioxide, 500),
				new FluidStack(IIContent.gasOxygen, 500), null, null,
				new FluidStack(IIContent.gasSulfurTrioxide, 1000), ItemStack.EMPTY, 1600, 100);

		new SmallChemicalReactorRecipe(new FluidStack(IIContent.gasSulfurTrioxide, 500),
				new FluidStack(FluidRegistry.WATER, 500), null, null,
				new FluidStack(IIContent.fluidSulfuricAcid, 1000), ItemStack.EMPTY, 1600, 100);

		//tier 2
		new SmallChemicalReactorRecipe(new FluidStack(IIContent.gasHydrogen, 500),
				new FluidStack(IEContent.fluidEthanol, 500), null,
				new IngredientStack(IIContent.itemMaterialCatalyst.getStack(MaterialsCatalyst.PLATINUM)),
				new FluidStack(IIContent.fluidAcetaldol, 1000), ItemStack.EMPTY, 1600, 100);

		new SmallChemicalReactorRecipe(new FluidStack(IIContent.fluidAmmonia, 320), null,
				new IngredientStack("dustFormaldehyde"), null, null,
				IIContent.itemMaterial.getStack(Materials.DUST_HEXAMINE), 1600, 100);

		new SmallChemicalReactorRecipe(new FluidStack(IIContent.fluidMethanol, 320),
				new FluidStack(IIContent.gasOxygen, 320), null,
				new IngredientStack("nuggetSilver"), null,
				IIContent.itemMaterial.getStack(Materials.DUST_FORMALDEHYDE, 2), 1600, 100);

		new SmallChemicalReactorRecipe(new FluidStack(IIContent.gasNitrogen, 100),
				new FluidStack(IIContent.gasHydrogen, 300), null,
				new IngredientStack(IIContent.itemMaterialCatalyst.getStack(MaterialsCatalyst.IRON)),
				new FluidStack(IIContent.fluidAmmonia, 400), ItemStack.EMPTY, 1600, 100);

		RefineryRecipe.addRecipe(new FluidStack(IIContent.fluidAmmonia, 200),
				new FluidStack(IIContent.gasHydrogen, 300), new FluidStack(IIContent.gasNitrogen, 100), 1024);

		RefineryRecipe.addRecipe(new FluidStack(IIContent.fluidAceticAcid, 1000),
				new FluidStack(IIContent.gasCO, 500), new FluidStack(IIContent.fluidMethanol, 500), 1024);

		RefineryRecipe.addRecipe(new FluidStack(IIContent.gasChlorine, 2000),
				new FluidStack(IIContent.fluidAceticAcid, 1000),
				new FluidStack(IIContent.fluidSodiumHypochlorite, 1000), 1024);

		new SmallChemicalReactorRecipe(new FluidStack(IIContent.gasHydrogen, 200),
				new FluidStack(IIContent.gasCO, 100), null,
				new IngredientStack(IIContent.itemMaterialCatalyst.getStack(MaterialsCatalyst.NICKEL)),
				new FluidStack(IIContent.fluidMethanol, 400), ItemStack.EMPTY, 1600, 100);

		new SmallChemicalReactorRecipe(new FluidStack(IIContent.fluidMethanol, 1000),
				new FluidStack(IIContent.gasCO, 1000),
				new IngredientStack("dustSodiumHydroxide"), null,
				new FluidStack(IIContent.fluidFormicAcid, 2000), ItemStack.EMPTY, 1600, 100);

		new SmallChemicalReactorRecipe(new FluidStack(IIContent.fluidNitricAcid, 100),
				new FluidStack(IIContent.fluidSulfuricAcid, 100),
				new IngredientStack("dustHexamine"), null, null,
				IIContent.itemMaterial.getStack(Materials.DUST_RDX), 1600, 100);

		//tier 2
		new SmallChemicalReactorRecipe(new FluidStack(IIContent.fluidSulfuricAcid, 1000), null,
				new IngredientStack("dustFluorite"), null,
				new FluidStack(IIContent.fluidHydrofluoricAcid, 500), ItemStack.EMPTY, 1600, 100);

		new SmallChemicalReactorRecipe(new FluidStack(IIContent.gasHydrogen, 1000),
				new FluidStack(IIContent.gasChlorine, 1000), null, null,
				new FluidStack(IIContent.fluidHydrochloricAcid, 2000), ItemStack.EMPTY, 1600, 100);

		new SmallChemicalReactorRecipe(new FluidStack(IIContent.fluidHydrochloricAcid, 750),
				new FluidStack(IIContent.fluidNitricAcid, 250), null, null,
				new FluidStack(IIContent.fluidAquaRegia, 1000), ItemStack.EMPTY, 1600, 100);

		new SmallChemicalReactorRecipe(new FluidStack(IIContent.fluidAquaRegia, 200), null,
				new IngredientStack("orePlatinum"), null,
				new FluidStack(IIContent.fluidChloroplatinicAcid, 200),
				IIContent.itemMaterialDust.getStack(MaterialsDust.PLATINUM_GROUP_RESIDUE), 1600, 100);

		new SmallChemicalReactorRecipe(new FluidStack(IIContent.fluidChloroplatinicAcid, 200),
				new FluidStack(IIContent.fluidAmmonia, 200), null, null,
				null, IIContent.itemMaterialDust.getStack(MaterialsDust.PLATINUM, 2), 1600, 100);

		new SmallChemicalReactorRecipe(new FluidStack(IIContent.fluidNitricAcid, 200), null,
				new IngredientStack("dustPotassiumHydroxide"), null, null,
				OreDictionary.getOres("dustSaltpeter").get(0).copy(), 1600, 100);

		//tier 2
		new SmallChemicalReactorRecipe(new FluidStack(IIContent.fluidNitricAcid, 500), null,
				new IngredientStack("materialRDX"), null, null,
				IIContent.itemMaterial.getStack(Materials.DUST_HMX), 1600, 100);

		new SmallChemicalReactorRecipe(new FluidStack(IIContent.fluidNitricAcid, 100),
				new FluidStack(IIContent.fluidAmmonia, 100), null, null, null,
				IIContent.itemMaterial.getStack(Materials.AMMONIUM_NITRATE), 1600, 100);

		//tier 2
		new SmallChemicalReactorRecipe(new FluidStack(IIContent.fluidAcetaldol, 100),
				new FluidStack(IIContent.fluidSulfuricAcid, 100), null,
				new IngredientStack(IIContent.itemMaterialCatalyst.getStack(MaterialsCatalyst.NICKEL)),
				new FluidStack(IIContent.gasButadiene, 200), ItemStack.EMPTY, 1600, 100);

		//tier 2
		new SmallChemicalReactorRecipe(new FluidStack(IIContent.fluidHydrofluoricAcid, 1000),
				new FluidStack(IEContent.fluidEthanol, 1000),
				new IngredientStack(new ItemStack(Items.POISONOUS_POTATO)), null,
				new FluidStack(IIContent.fluidAtropine, 1000), ItemStack.EMPTY, 1600, 100);

		new SmallChemicalReactorRecipe(new FluidStack(IEContent.fluidPlantoil, 1000), null,
				new IngredientStack("dustSodiumHydroxide"), null,
				new FluidStack(IIContent.fluidGlycerin, 1000), ItemStack.EMPTY, 1600, 100);

		new SmallChemicalReactorRecipe(new FluidStack(FluidRegistry.WATER, 1000), null,
				new IngredientStack("dustSodium"), null,
				new FluidStack(IIContent.gasHydrogen, 200),
				IIContent.itemMaterial.getStack(Materials.SODIUM_HYDROXIDE), 1600, 100);

		new SmallChemicalReactorRecipe(new FluidStack(FluidRegistry.WATER, 1000), null,
				new IngredientStack("dustPotassium"), null,
				null, IIContent.itemMaterial.getStack(Materials.POTASSIUM_HYDROXIDE), 1600, 100);

		new SmallChemicalReactorRecipe(new FluidStack(IIContent.gasCO2, 1000),
				new FluidStack(IIContent.fluidAmmonia, 1000),
				new IngredientStack("dustSodiumHydroxide"), null,
				null, IIContent.itemMaterial.getStack(Materials.SODIUM_CARBONATE), 1600, 100);

		new SmallChemicalReactorRecipe(new FluidStack(IIContent.gasCO, 500),
				new FluidStack(IIContent.fluidMethanol, 500), null, null,
				new FluidStack(IIContent.fluidAceticAcid, 1000), ItemStack.EMPTY, 1600, 100);

		new SmallChemicalReactorRecipe(new FluidStack(IIContent.fluidSulfuricAcid, 500),
				new FluidStack(FluidRegistry.WATER, 500), null, null,
				null, OreDictionary.getOres("dustSulfur").get(0).copy(), 1600, 100);

		new SmallChemicalReactorRecipe(new FluidStack(FluidRegistry.WATER, 500),
				new FluidStack(IIContent.gasHydrogen, 500), null,
				new IngredientStack(IIContent.itemMaterialCatalyst.getStack(MaterialsCatalyst.IRON)),
				new FluidStack(IIContent.fluidHydrogenPeroxide, 1000), ItemStack.EMPTY, 1600, 100);

		new SmallChemicalReactorRecipe(new FluidStack(IIContent.gasHydrogenSulfide, 200), null,
				new IngredientStack("dustZinc"), null, null,
				IIContent.itemMaterial.getStack(Materials.ZINC_SULFIDE), 1600, 100);

		new SmallChemicalReactorRecipe(new FluidStack(IIContent.gasChlorine, 1000), null,
				new IngredientStack("dustSodiumHydroxide"), null,
				new FluidStack(IIContent.fluidSodiumHypochlorite, 1000), ItemStack.EMPTY, 1600, 100);

		//tier 2
		new SmallChemicalReactorRecipe(new FluidStack(IIContent.fluidNitricAcid, 500),
				new FluidStack(IIContent.fluidGlycerin, 500), null, null,
				new FluidStack(IIContent.fluidNitroglycerin, 1000), ItemStack.EMPTY, 1600, 100);

		//tier 2
		new SmallChemicalReactorRecipe(new FluidStack(IIContent.gasHydrogen, 1000), null,
				new IngredientStack("dustSulfur"), null,
				new FluidStack(IIContent.gasHydrogenSulfide, 1000), ItemStack.EMPTY, 1600, 100);

		//tier 2
		new SmallChemicalReactorRecipe(new FluidStack(IIContent.fluidHydrogenPeroxide, 100),
				new FluidStack(IIContent.fluidAmmonia, 100), null, null,
				new FluidStack(IIContent.fluidHydrazine, 150), ItemStack.EMPTY, 1600, 100);

		//tier 2
		new SmallChemicalReactorRecipe(new FluidStack(IIContent.gasButadiene, 1000), null,
				new IngredientStack("dustSulfur"),
				new IngredientStack(IIContent.itemMaterialCatalyst.getStack(MaterialsCatalyst.IRON)), null,
				IIContent.itemMaterial.getStack(Materials.SYNTHETIC_RUBBER_CRUMBS, 10), 1600, 100);

		new SmallChemicalReactorRecipe(new FluidStack(IEContent.fluidEthanol, 1000),
				new FluidStack(IIContent.gasChlorine, 1000), null, null,
				new FluidStack(IIContent.gasTearGas, 1000), ItemStack.EMPTY, 1600, 100);

		//tier 2
		new SmallChemicalReactorRecipe(new FluidStack(IIContent.fluidHydrofluoricAcid, 1000),
				new FluidStack(IEContent.fluidEthanol, 1000),
				new IngredientStack("dustSalt"), null,
				new FluidStack(IIContent.gasMustardGas, 1000), ItemStack.EMPTY, 1600, 100);

		//tier 2
		new SmallChemicalReactorRecipe(new FluidStack(IIContent.gasChlorine, 1000),
				new FluidStack(IIContent.gasCO, 1000), null, null,
				new FluidStack(IIContent.gasPhosgene, 1000), ItemStack.EMPTY, 1600, 100);

		//tier 2
		new SmallChemicalReactorRecipe(new FluidStack(IEContent.fluidEthanol, 1000),
				new FluidStack(IIContent.fluidAmmonia, 1000),
				new IngredientStack(IIContent.itemMaterial.getStack(Materials.WHITE_PHOSPHORUS)), null,
				new FluidStack(IIContent.gasSarin, 1000), ItemStack.EMPTY, 1600, 100);

		//tier 2
		new SmallChemicalReactorRecipe(new FluidStack(IIContent.gasChlorine, 1000),
				new FluidStack(IIContent.fluidAmmonia, 1000),
				new IngredientStack(IIContent.itemMaterial.getStack(Materials.WHITE_PHOSPHORUS)), null,
				new FluidStack(IIContent.gastabun, 1000), ItemStack.EMPTY, 1600, 100);

		new SmallChemicalReactorRecipe(new FluidStack(IIContent.gasOxygen, 500),
				new FluidStack(IIContent.fluidAmmonia, 500), null,
				new IngredientStack(IIContent.itemMaterialCatalyst.getStack(MaterialsCatalyst.PLATINUM)),
				new FluidStack(IIContent.gasNitrousOxide, 1000), ItemStack.EMPTY, 1600, 100);

		RefineryRecipe.addRecipe(new FluidStack(IIContent.gasNitrogenDioxide, 200),
				new FluidStack(IIContent.gasNitrousOxide, 200), new FluidStack(IIContent.gasOxygen, 100), 1024);

		new SmallChemicalReactorRecipe(new FluidStack(IIContent.gasNitrogenDioxide, 300),
				new FluidStack(FluidRegistry.WATER, 100), null, null,
				new FluidStack(IIContent.fluidNitricAcid, 200), ItemStack.EMPTY, 1600, 100);

		addInkRecipes();

		addSmeltingRecipes();
		addArcFurnaceRecyclingRecipes();
		CrusherRecipe.removeRecipesForInput(IIContent.blockOre.getStack(Ores.PLATINUM));
		CrusherRecipe.removeRecipesForInput(IIContent.itemMaterialDust.getStack(MaterialsDust.PLATINUM));
		ArcFurnaceRecipe.removeRecipes(IIContent.itemMaterialIngot.getStack(MaterialsIngot.PLATINUM));

		addAmmunitionCasingRecipes();
		addRubberRecipes();
		addDuraluminiumRecipes();
		addSolderRecipes();
		addStainlessRecipies();

		MixerRecipe.addRecipe(new FluidStack(IIContent.fluidEtchingAcid, 1000),
				new FluidStack(IIContent.gasChlorine, 500), new Object[]{"dustIron"}, 4800);

		MixerRecipe.addRecipe(new FluidStack(IIContent.fluidBrine, 750),
				new FluidStack(FluidRegistry.WATER, 750), new Object[]{"dustSalt"}, 3200);

		MixerRecipe.addRecipe(new FluidStack(IIContent.fluidFertilizer, 1000),
				new FluidStack(FluidRegistry.WATER, 1000), new Object[]{"dustAmmoniumNitrate"}, 3200);

		MixerRecipe.addRecipe(new FluidStack(IIContent.fluidHerbicide, 1000),
				new FluidStack(IIContent.fluidAceticAcid, 1000), new Object[]{"dustIron"}, 3200);

		MixerRecipe.addRecipe(new FluidStack(IIContent.fluidDecontaminant, 1000),
				new FluidStack(IIContent.fluidSodiumHypochlorite, 1000), new Object[]{"dustSodiumCarbonate"}, 3200);

		recipeRegistry.register(new RecipeLogisticTagCraftingHandler().setRegistryName(ImmersiveIntelligence.MODID, "logi_tag_applying"));
	}

	/**
	 * Removes a recipe from IE or II, allowing the opposite to add one replacing it
	 *
	 * @param recipeRegistry The recipe registry to remove from
	 * @param replace        Whether to remove the recipe from IE or II
	 * @param path           The common path of the recipe
	 */
	private static void replaceRecipe(IForgeRegistryModifiable<IRecipe> recipeRegistry, boolean replace, String path)
	{
		replaceRecipe(recipeRegistry, replace, path, path);
	}

	/**
	 * Removes a recipe from IE or II, allowing the opposite to add one replacing it
	 *
	 * @param recipeRegistry The recipe registry to remove from
	 * @param replace        Whether to remove the recipe from IE or II
	 * @param pathIE         The path of the IE recipe
	 * @param pathII         The path of the II recipe
	 */
	private static void replaceRecipe(IForgeRegistryModifiable<IRecipe> recipeRegistry, boolean replace, String pathIE, String pathII)
	{
		recipeRegistry.remove(replace?IIReference.RES_IE.with(pathIE): IIReference.RES_II.with(pathII));
	}

	private static void addDataProgrammingRecipes()
	{
		//Empty Punchtape
		new DataProgrammingRecipe(new IngredientStack("punchtapeEmpty"), false,
				(stack, dataIn, machineStorage) -> {
					ItemStack output = new ItemStack(IIContent.itemPunchtape, 1, 0);
					((ItemIIPunchtape)output.getItem()).writeDataToItem(output, dataIn);
					return output;
				});

		//Written Punchtape
		new DataProgrammingRecipe(IIContent.itemPunchtape.getIngredientStack(1), false,
				(stack, dataIn, machineStorage) -> {
					machineStorage.accept(((ItemIIPunchtape)stack.getItem()).getStoredData(stack));
					return stack;
				});

		//Radio Explosives
		new DataProgrammingRecipe(IIContent.blockRadioExplosives.getIngredientStack(IIBlockTypes_Mine.MAIN, 1), true,
				(stack, dataIn, machineStorage) -> {
					ItemNBTHelper.setTagCompound(stack, "programmed_data", dataIn.serializeNBT());
					return stack;
				});
	}

	private static void addPrintingRecipes()
	{
		new PrintingRecipe(new IngredientStack("pageEmpty"), "text", new PrintFunction()
		{
			@Override
			public ItemStack apply(ItemStack input, DataPacket data)
			{
				return IIContent.itemPrintedPage.getStack(PageType.TEXT,
						nbt -> nbt.withString("text", data.get('t').toString())
				);
			}

			@Override
			public int[] getInkTypesRequired(DataPacket data)
			{
				float c = 0, m = 0, y = 0, k = 0;
				String text = data.get('t').toString();
				if(!text.isEmpty())
				{
					Pattern pattern = Pattern.compile("<hexcol;([A-Fa-f0-9]{6});(.*?)>");
					Matcher matcher = pattern.matcher(text);

					while(matcher.find())
					{
						//Get CMYK proportions
						float[] cmykValues = IIColor.fromHex(matcher.group(1)).getCMYK();

						//Calculate ink usage based on CMYK percentages
						c += PrintingPress.printInkUsage*cmykValues[0];
						m += PrintingPress.printInkUsage*cmykValues[1];
						y += PrintingPress.printInkUsage*cmykValues[2];
						k += PrintingPress.printInkUsage*cmykValues[3];
					}

					//For all other text calculate the black ink cost
					k += pattern.matcher(text)
							.replaceAll("")
							.replaceAll(" ", "")
							.length()*PrintingPress.printInkUsage;
				}
				return new int[]{(int)c, (int)m, (int)y, (int)k};
			}
		});
		new PrintingRecipe(new IngredientStack("pageEmpty"), "code", new PrintFunction()
		{
			@Override
			public ItemStack apply(ItemStack input, DataPacket data)
			{
				return IIContent.itemPrintedPage.getStack(PageType.CODE,
						nbt -> nbt.withString("text", data.get('t').toString())
				);
			}

			@Override
			public int[] getInkTypesRequired(DataPacket data)
			{
				String text = data.get('t').toString();
				return new int[]{0, 0, 0, text.length()*PrintingPress.printInkUsage};
			}
		});
		//Data to Punchtape printing
		new PrintingRecipe(new IngredientStack("punchtapeEmpty"), "punchtape", new PrintFunction()
		{
			@Override
			public ItemStack apply(ItemStack input, DataPacket data)
			{
				ItemStack stack = IIContent.itemPunchtape.getStack(1);
				DataPacket cloned = data.clone();
				cloned.remove('a', 'm', 't');
				IIContent.itemPunchtape.writeDataToItem(stack, cloned);
				return stack;
			}

			@Override
			public int[] getInkTypesRequired(DataPacket data)
			{
				return new int[]{0, 0, 0, 0};
			}

			@Nullable
			@Override
			public Upgrade getUpgradeRequired()
			{
				return IIContent.UPGRADE_PRESS_PUNCHTAPES;
			}
		});
		//Logistic tag printing
		new PrintingRecipe(new IngredientStack("pageEmpty"), "logi_tag", new PrintFunction()
		{
			@Override
			public ItemStack apply(ItemStack input, DataPacket data)
			{
				LogisticTag logiTag = new LogisticTag(data);
				return IIContent.itemLogisticTag.getStack(logiTag, 1);
			}

			@Override
			public int[] getInkTypesRequired(DataPacket data)
			{
				return new int[]{0, 0, 0, PrintingPress.printInkUsageLogiTag};
			}
		});
	}

	private static void addDecontaminatorRecipes()
	{
		//Decontaminate wasteland
		DecontaminatorHandler.register(IIContent.fluidDecontaminant.getName(), new Treatment()
		{
			private boolean isScorchedDirt(IBlockState state)
			{
				if(state.getBlock()!=IIContent.blockScorched)
					return false;
				ScorchedType type = state.getValue(IIContent.blockScorched.property);
				return type==ScorchedType.DIRT||type==ScorchedType.DIRT_DARK;
			}

			@Override
			public boolean matches(World world, BlockPos pos, IBlockState state)
			{
				return isScorchedDirt(state)||world.getBiome(pos)==IIContent.biomeWasteland;
			}

			@Override
			public boolean apply(WorldServer world, BlockPos pos, IBlockState state, int dose)
			{
				if(isScorchedDirt(state)&&!world.setBlockState(pos, Blocks.DIRT.getDefaultState(), 3))
					return false;
				if(world.getBiome(pos)==IIContent.biomeWasteland)
				{
					IIUtils.restoreBiome(world, pos, biome -> biome==IIContent.biomeWasteland);
					RadiationHandler.INSTANCE.reduceRadiationAt(world.provider.getDimension(), pos,
							IIConfig.Machines.Decontaminator.radiationReduction);
				}
				return true;
			}
		});

		//Fertilise soil and crops
		DecontaminatorHandler.register(IIContent.fluidFertilizer.getName(), new Treatment()
		{
			@Override
			public boolean matches(World world, BlockPos pos, IBlockState state)
			{
				return state.getBlock()==Blocks.DIRT||
						state.getBlock() instanceof BlockCrops crop&&!crop.isMaxAge(state);
			}

			@Override
			public boolean apply(WorldServer world, BlockPos pos, IBlockState state, int dose)
			{
				if(state.getBlock()==Blocks.DIRT)
					return world.setBlockState(pos, Blocks.GRASS.getDefaultState(), 3);
				BlockCrops crop = (BlockCrops)state.getBlock();
				crop.grow(world, pos, state);
				return world.getBlockState(pos)!=state;
			}
		});

		//Remove unwanted vegetation
		DecontaminatorHandler.register(IIContent.fluidHerbicide.getName(), new Treatment()
		{
			@Override
			public boolean matches(World world, BlockPos pos, IBlockState state)
			{
				return state.getBlock()==Blocks.GRASS||state.getBlock()==Blocks.TALLGRASS||state.getBlock() instanceof BlockCrops;
			}

			@Override
			public boolean apply(WorldServer world, BlockPos pos, IBlockState state, int dose)
			{
				return world.setBlockState(pos, (state.getBlock()==Blocks.GRASS?Blocks.DIRT: Blocks.AIR).getDefaultState(), 3);
			}
		});
	}

	private static void addAtmosphericCondenserRecipes()
	{
		int energy = AtmosphericCondenser.energyPerTick;
		int ticks = AtmosphericCondenser.ticksPerCycle;
		new AtmosphericCondenserRecipe(DimensionType.OVERWORLD.getName(),
				new FluidStack(IIContent.gasArgon, AtmosphericCondenser.argonPerCycle),
				new FluidStack(IIContent.gasNitrogen, AtmosphericCondenser.nitrogenPerCycle),
				new FluidStack(IIContent.gasOxygen, AtmosphericCondenser.oxygenPerCycle),
				energy, ticks, AtmosphericCondenserRecipe.IMAGE_DIRECTORY.with("overworld.png"));
		new AtmosphericCondenserRecipe(DimensionType.NETHER.getName(),
				new FluidStack(IIContent.gasSulfurDioxide, 300), new FluidStack(IIContent.gasCO2, 650),
				new FluidStack(IIContent.gasOxygen, 50), energy, ticks, AtmosphericCondenserRecipe.IMAGE_DIRECTORY.with("nether.png"));
		new AtmosphericCondenserRecipe(DimensionType.THE_END.getName(),
				new FluidStack(IIContent.gasHydrogen, 65), new FluidStack(IIContent.gasNitrogen, 30),
				new FluidStack(IIContent.gasArgon, 5), energy, ticks, AtmosphericCondenserRecipe.IMAGE_DIRECTORY.with("end.png"));
	}

	private static void addFlowBatteryRecipes()
	{
		FlowBatteryRecipe.addFluid(IIContent.fluidChromiumIron, IIContent.fluidChromiumIronCharged, FlowBattery.chromiumIronEfficiency);
		FlowBatteryRecipe.addFluid(IIContent.fluidIronChloride, IIContent.fluidIronChlorideCharged, FlowBattery.ironChlorideEfficiency);
		FlowBatteryRecipe.addFluid(IIContent.fluidLeadAcid, IIContent.fluidLeadAcidCharged, FlowBattery.leadAcidEfficiency);
		FlowBatteryRecipe.addFluid(IIContent.fluidZincChloride, IIContent.fluidZincChlorideCharged, FlowBattery.zincChlorideEfficiency);

		MixerRecipe.addRecipe(new FluidStack(IIContent.fluidIronChloride, 1000),
				new FluidStack(IIContent.fluidBrine, 1000), new Object[]{"dustIron"}, 4800);
		MixerRecipe.addRecipe(new FluidStack(IIContent.fluidChromiumIron, 1000),
				new FluidStack(IIContent.fluidBrine, 1000), new Object[]{"dustIron", "dustChromium"}, 6400);
		MixerRecipe.addRecipe(new FluidStack(IIContent.fluidLeadAcid, 1000),
				new FluidStack(IIContent.fluidSulfuricAcid, 1000), new Object[]{"dustLead"}, 4800);
		MixerRecipe.addRecipe(new FluidStack(IIContent.fluidZincChloride, 1000),
				new FluidStack(IIContent.fluidBrine, 1000), new Object[]{"dustZinc"}, 3200);
	}

	private static void addElectrolyzerRecipes()
	{
		//Immersive Engineering can into space???
		new ElectrolyzerRecipe(FluidRegistry.getFluidStack("water", 750),
				FluidRegistry.getFluidStack("oxygen", 250),
				FluidRegistry.getFluidStack("hydrogen", 500),
				160, 80);
		new ElectrolyzerRecipe(FluidRegistry.getFluidStack("brine", 750),
				FluidRegistry.getFluidStack("chlorine", 375),
				FluidRegistry.getFluidStack("hydrogen", 375),
				160, 80);

		//Why Realism when you have Immersiveness ^^
		new ElectrolyzerRecipe(new FluidStack(IIContent.gasCO2, 750), new FluidStack(IIContent.gasCO, 500),
				new FluidStack(IIContent.gasOxygen, 250), 160, 160);
		RefineryRecipe.addRecipe(new FluidStack(IIContent.fluidRocketPropellant, 8),
				new FluidStack(IIContent.gasOxygen, 4), new FluidStack(IIContent.gasHydrogen, 4), 1024);

	}

	private static void addColoringRecipes(IForgeRegistry<IRecipe> registry)
	{
		addColoringRecipe(registry, IIContent.itemTracerPowder, 0, ItemIITracerPowder.NBT_TRACER_COLOUR, "tracer_powder_colour");
		addColoringRecipe(registry, IIContent.itemTracerPowder, 1, ItemIITracerPowder.NBT_TRACER_COLOUR, "flare_powder_colour");

		addColoringRecipe(registry, IIContent.itemAdvancedPowerPack, -1,
				ItemIIAdvancedPowerPack.NBT_COLOR, "advanced_powerpack_coloring");

		addColoringRecipe(registry, IIContent.itemLightEngineerHelmet, -1,
				ItemIIUpgradeableArmor.NBT_COLOR, "light_engineer_armor_helmet_coloring");
		addColoringRecipe(registry, IIContent.itemLightEngineerChestplate, -1,
				ItemIIUpgradeableArmor.NBT_COLOR, "light_engineer_armor_chestplate_coloring");
		addColoringRecipe(registry, IIContent.itemLightEngineerLeggings, -1,
				ItemIIUpgradeableArmor.NBT_COLOR, "light_engineer_armor_leggings_coloring");
		addColoringRecipe(registry, IIContent.itemLightEngineerBoots, -1,
				ItemIIUpgradeableArmor.NBT_COLOR, "light_engineer_armor_boots_coloring");
	}

	private static void addColoringRecipe(IForgeRegistry<IRecipe> registry, Item item, int meta, String colorTag, String recipeName)
	{
		registry.register(new RecipeRGBColouration((s) ->
				(OreDictionary.itemMatches(new ItemStack(item, 1, meta==-1?0: meta), s, meta!=-1)),
				(s) -> (ItemNBTHelper.hasKey(s, colorTag)?ItemNBTHelper.getInt(s, colorTag): 0xffffff),
				(s, i) -> ItemNBTHelper.setInt(s, colorTag, i)).setRegistryName(ImmersiveIntelligence.MODID, recipeName));
	}

	public static void addCircuitRecipes()
	{
		//Allow me to introduce you to Immersive Gregineering™

		if(Overrides.changeCircuitProduction)
		{
			BlueprintCraftingRecipe.recipeList.get("components").removeIf(blueprintCraftingRecipe -> blueprintCraftingRecipe.output.isItemEqual(BASIC_CIRCUIT));

			BlueprintCraftingRecipe.addRecipe("basic_circuits",
					IIContent.itemMaterial.getStack(Materials.BASIC_CIRCUIT_BOARD_RAW, 3),
					new ItemStack(IEContent.blockStoneDecoration, 2, BlockTypes_StoneDecoration.INSULATING_GLASS.getMeta()),
					"plateCopper"
			);

			/*BlueprintCraftingRecipe.addRecipe("basic_circuits",
					IIContent.itemMaterial.getStack(Materials.BASIC_CIRCUIT_BOARD_RAW, 3),
					new ItemStack(IEContent.blockStoneDecoration, 1, BlockTypes_StoneDecoration.INSULATING_GLASS.getMeta()),
					"plateCopper",
					"templateCircuit"
			);*/

			BlueprintCraftingRecipe.addRecipe("basic_circuits", BASIC_CIRCUIT,
					"circuitBasicEtched",
					new IngredientStack("chipBasic", 2),
					"springSolder"
			);

			BlueprintCraftingRecipe.addRecipe("advanced_circuits",
					IIContent.itemMaterial.getStack(Materials.ADVANCED_CIRCUIT_BOARD_RAW),
					new IngredientStack("circuitBasicRaw", 2),
					"plateAdvancedElectronicAlloy"
			);
			BlueprintCraftingRecipe.addRecipe("advanced_circuits",
					IIContent.itemMaterial.getStack(Materials.ADVANCED_CIRCUIT_BOARD),
					"circuitAdvancedEtched",
					new IngredientStack("chipAdvanced", 2),
					"springSolder"
			);

			BlueprintCraftingRecipe.addRecipe("advanced_circuits",
					IIContent.itemMaterial.getStack(Materials.CRYPTOGRAPHIC_CIRCUIT_BOARD),
					"circuitAdvanced",
					new ItemStack(IEContent.itemMaterial, 2, 9),
					"springSolder");

			BlueprintCraftingRecipe.addRecipe("processors",
					IIContent.itemMaterial.getStack(Materials.PROCESSOR_CIRCUIT_BOARD_RAW),
					new IngredientStack("circuitAdvancedRaw", 2),
					new IngredientStack("plateAdvancedElectronicAlloy", 1)
			);
			BlueprintCraftingRecipe.addRecipe("processors",
					IIContent.itemMaterial.getStack(Materials.PROCESSOR_CIRCUIT_BOARD),
					"circuitProcessorEtched",
					new IngredientStack("chipProcessor", 2),
					"springSolder"
			);

		}

		//Circuits
		new ChemicalBathRecipe(IIContent.itemMaterial.getStack(Materials.BASIC_CIRCUIT_BOARD_ETCHED), new IngredientStack("circuitBasicRaw"),
				FluidRegistry.getFluidStack("etching_acid", 500), 15000, 360, false);
		new ChemicalBathRecipe(IIContent.itemMaterial.getStack(Materials.ADVANCED_CIRCUIT_BOARD_ETCHED), new IngredientStack("circuitAdvancedRaw"),
				FluidRegistry.getFluidStack("etching_acid", 1000), 150000, 560, false);
		new ChemicalBathRecipe(IIContent.itemMaterial.getStack(Materials.PROCESSOR_CIRCUIT_BOARD_ETCHED), new IngredientStack("circuitProcessorRaw"),
				FluidRegistry.getFluidStack("etching_acid", 2000), 1500000, 720, false);

//4x Vacuum tube + 1 x copper nugget = 2 x copper wire, 1 x iron plate, 1 x glass block
		new PrecisionAssemblerRecipe(
				new ItemStack(IEContent.itemMaterial, 4, 26),
				new ItemStack(IEContent.itemMetal, 1, 20),

				new IngredientStack[]{new IngredientStack("plateIron"), new IngredientStack("wireCopper", 2), new IngredientStack("blockGlass")},

				new String[]{"inserter", "solderer", "drill"},
				new String[]{"drill work main", "solderer work first", "inserter pick first", "inserter drop main", "solderer work main", "drill work second", "inserter pick second", "inserter drop main", "inserter pick third", "inserter drop main", "solder work main"},

				12000,
				1.0f
		);

		//1x Basic Electronic Component =  2x vacuum tube + nickel plate + 4 x redstone dust
		new PrecisionAssemblerRecipe(
				IIContent.itemMaterial.getStack(Materials.BASIC_ELECTRONIC_ELEMENT),
				ItemStack.EMPTY,

				new IngredientStack[]{new IngredientStack("electronTube"), new IngredientStack("plateNickel"), new IngredientStack("dustRedstone", 4), new IngredientStack("springSolder")},

				new String[]{"inserter", "solderer", "drill"},
				new String[]{"inserter pick second", "inserter drop main", "drill work main", "inserter pick first", "inserter drop main", "solderer work main", "inserter pick third", "inserter drop main", "solderer work main"},

				18000,
				1.0f
		);

		new PrecisionAssemblerRecipe(
				IIContent.itemMaterial.getStack(Materials.ADVANCED_ELECTRON_TUBE),
				ItemStack.EMPTY,

				new IngredientStack[]{new IngredientStack("plateSteel"), new IngredientStack("wireTungsten", 2), new IngredientStack("electronTube", 2)},

				new String[]{"inserter", "solderer", "drill"},
				new String[]{"inserter pick first", "inserter drop main", "drill work main", "inserter pick second", "inserter drop main", "solderer work main", "inserter pick third", "inserter drop main", "solderer work main"},

				24000,
				1.25f
		);

		new PrecisionAssemblerRecipe(
				IIContent.itemMaterial.getStack(Materials.ADVANCED_ELECTRONIC_ELEMENT),
				ItemStack.EMPTY,

				new IngredientStack[]{new IngredientStack("electronTubeAdvanced"), new IngredientStack("chipBasic"), new IngredientStack("springSolder")},

				new String[]{"inserter", "solderer", "drill"},
				new String[]{"inserter pick second", "inserter drop main", "drill work main", "solderer work main", "inserter pick first", "inserter drop main", "solderer work main"},

				32000,
				1.25f
		);

		new PrecisionAssemblerRecipe(
				IIContent.itemMaterial.getStack(Materials.TRANSISTOR, 4),
				ItemStack.EMPTY,

				new IngredientStack[]{new IngredientStack("plateSilicon", 2), new IngredientStack("plateAdvancedElectronicAlloy"), new IngredientStack("plateAluminum"), new IngredientStack("dyeBlack"), new IngredientStack("springSolder")},

				new String[]{"inserter", "solderer", "drill"},
				new String[]{"inserter pick first", "inserter drop main", "drill work main", "solderer work first", "drill work main", "inserter pick second", "inserter drop main", "solderer work main", "inserter pick third", "inserter drop main", "solderer work main"},

				50000,
				0.9f
		);

		new PrecisionAssemblerRecipe(
				IIContent.itemMaterial.getStack(Materials.PROCESSOR_ELECTRONIC_ELEMENT),
				IIContent.itemMaterialNugget.getStack(MaterialsNugget.SILICON),

				new IngredientStack[]{new IngredientStack("transistor", 32), new IngredientStack("electronTubeAdvanced", 2), new IngredientStack("springSolder")},

				new String[]{"inserter", "solderer", "buzzsaw"},
				new String[]{"inserter pick first", "inserter drop main", "solderer work first", "buzzsaw work main", "solderer work main", "inserter pick second", "inster drop main", "buzzsaw work main", "solderer work main"},

				500000,
				1.5f
		);
	}

	public static void addSiliconProcessingRecipes()
	{
		new PrecisionAssemblerRecipe(
				IIContent.itemMaterialPlate.getStack(MaterialsPlate.SILICON),
				ItemStack.EMPTY,

				new IngredientStack[]{new IngredientStack("bouleSilicon")},

				new String[]{"buzzsaw"},
				new String[]{"buzzsaw work main"},

				24000,
				3f
		);

		new PrecisionAssemblerRecipe(
				IIContent.itemMaterialIngot.getStack(MaterialsIngot.SILICON),
				ItemStack.EMPTY,

				new IngredientStack[]{new IngredientStack("bouleSilicon")},

				new String[]{"hammer", "buzzsaw"},
				new String[]{"hammer work main", "hammer work main", "buzzsaw work main", "hammer work main"},

				24000,
				1f
		);


		CrusherRecipe.addRecipe(
				IIContent.itemMaterialGem.getStack(MaterialsGem.PHOSPHORUS, 2),
				new IngredientStack("oreOverworldphosphorus"),
				3200
		);

		CrusherRecipe.addRecipe(
				IIContent.itemMaterialGem.getStack(MaterialsGem.FLUORITE, 2),
				new IngredientStack("oreOverworldfluorite"),
				3200
		);

		CrusherRecipe.removeRecipesForInput(new ItemStack(Items.QUARTZ));
		CrusherRecipe.addRecipe(
				IIContent.itemMaterialDust.getStack(MaterialsDust.QUARTZ_DIRTY),
				new IngredientStack("gemQuartz"),
				3200
		);

		new ChemicalBathRecipe(
				IIContent.itemMaterialDust.getStack(MaterialsDust.QUARTZ),
				new IngredientStack("dustQuartzDirty"),
				new FluidStack(IIContent.fluidHydrofluoricAcid, 1000),
				4200, 240, false
		);

		new ChemicalBathRecipe(
				IIContent.itemMaterialDust.getStack(MaterialsDust.RARE_EARTH_BLEND),
				new IngredientStack("dustPlatinumGroupResidue"),
				new FluidStack(IIContent.fluidHydrofluoricAcid, 500),
				4200, 240, false
		);

		ArcFurnaceRecipe.addRecipe(
				IIContent.itemMaterial.getStack(Materials.SILICON_DIOXIDE),
				new IngredientStack("sand"),
				ItemStack.EMPTY,
				400, 512
		);

		ArcFurnaceRecipe.addRecipe(
				IIContent.itemMaterialBoule.getStack(MaterialsBoule.SILICON),
				new IngredientStack(IIContent.itemMaterial.getStack(Materials.SILICON_DIOXIDE)),
				ItemStack.EMPTY,
				400, 512,
				new ItemStack(Items.COAL)
		);
	}

	public static void addInkRecipes()
	{
		MixerRecipe.addRecipe(new FluidStack(IIContent.fluidInkCyan, 1000),
				new FluidStack(FluidRegistry.WATER, 500), new Object[]{"dyeCyan"}, 3200);
		MixerRecipe.addRecipe(new FluidStack(IIContent.fluidInkYellow, 1000),
				new FluidStack(FluidRegistry.WATER, 500), new Object[]{"dyeYellow"}, 3200);
		MixerRecipe.addRecipe(new FluidStack(IIContent.fluidInkMagenta, 1000),
				new FluidStack(FluidRegistry.WATER, 500), new Object[]{"dyeMagenta"}, 3200);
		MixerRecipe.addRecipe(new FluidStack(IIContent.fluidInkBlack, 1000),
				new FluidStack(FluidRegistry.WATER, 500), new Object[]{"dyeBlack"}, 3200);
	}

	public static void addBulletPressRecipes()
	{

		addMetalPressBullet(Casing.ARTILLERY_8BCAL,
				new IngredientStack("plateBrass", 4),
				PressMolds.HOWITZER, 2800);
		addMetalPressBullet(Casing.MEDIUM_ARTILLERY_6BCAL,
				new IngredientStack("plateBrass", 3),
				PressMolds.MEDIUM_HOWITZER, 2500);
		addMetalPressBullet(Casing.MORTAR_6BCAL,
				new IngredientStack("plateAluminum", 3),
				PressMolds.MORTAR, 2500);
		addMetalPressBullet(Casing.LIGHT_ARTILLERY_6BCAL,
				new IngredientStack("plateBrass", 3),
				PressMolds.LIGHT_HOWITZER, 2200);
		addMetalPressBullet(Casing.LIGHT_GUN_4BCAL,
				new IngredientStack("ingotBrass", 2),
				PressMolds.LIGHT_GUN, 1600);

		addMetalPressBullet(Casing.AUTOCANNON_3BCAL,
				new IngredientStack("ingotBrass", 2),
				PressMolds.AUTOCANNON, 1600);

		addMetalPressBullet(Casing.MG_2BCAL,
				new IngredientStack("ingotBrass"),
				PressMolds.MACHINEGUN, 1600);
		addMetalPressBullet(Casing.STG_1BCAL,
				new IngredientStack("ingotBrass"),
				PressMolds.ASSAULT_RIFLE, 1400);
		addMetalPressBullet(Casing.SMG_1BCAL,
				new IngredientStack("ingotBrass"),
				PressMolds.SUBMACHINEGUN, 1200);

		addMetalPressBullet(Casing.NAVAL_MINE,
				new IngredientStack("plateSteel", 4),
				PressMolds.NAVAL_MINE, 4800);
		addMetalPressBullet(Casing.TRIPMINE,
				new IngredientStack("plateSteel", 2),
				PressMolds.TRIPMINE, 3600);
		addMetalPressBullet(Casing.TELLERMINE,
				new IngredientStack("plateSteel", 2),
				PressMolds.TELLERMINE, 3600);

		MetalPressRecipe.removeRecipes(new ItemStack(IEContent.itemBullet, 2, 0));
		MetalPressRecipe.addRecipe(new ItemStack(IEContent.itemBullet, 3, 0),
				"ingotBrass",
				new ItemStack(IEContent.itemMold, 1, 3), 2800);

		//Magazines

		BlueprintCraftingRecipe.addRecipe("bullet_magazines",
				IIContent.itemBulletMagazine.getStack(Magazines.MACHINEGUN),
				new IngredientStack("plateSteel", 2),
				new IngredientStack("springSteel"));

		BlueprintCraftingRecipe.addRecipe("bullet_magazines",
				IIContent.itemBulletMagazine.getStack(Magazines.RIFLE),
				new IngredientStack("plateSteel", 2),
				new IngredientStack("springSteel"));

		BlueprintCraftingRecipe.addRecipe("bullet_magazines",
				IIContent.itemBulletMagazine.getStack(Magazines.SUBMACHINEGUN),
				new IngredientStack("plateSteel", 2),
				new IngredientStack("springSteel"));

		BlueprintCraftingRecipe.addRecipe("bullet_magazines",
				IIContent.itemBulletMagazine.getStack(Magazines.ASSAULT_RIFLE),
				new IngredientStack("plateSteel", 2),
				new IngredientStack("springSteel"));

		BlueprintCraftingRecipe.addRecipe("bullet_magazines",
				IIContent.itemBulletMagazine.getStack(Magazines.SUBMACHINEGUN_DRUM),
				new IngredientStack("plateSteel", 5),
				new IngredientStack("springSteel"));

		BlueprintCraftingRecipe.addRecipe("bullet_magazines",
				IIContent.itemBulletMagazine.getStack(Magazines.AUTOCANNON),
				new IngredientStack("plateSteel", 3),
				new IngredientStack("springSteel", 2));

		BlueprintCraftingRecipe.addRecipe("bullet_magazines",
				IIContent.itemBulletMagazine.getStack(Magazines.CPDS_DRUM),
				new IngredientStack("plateSteel", 8),
				new IngredientStack(new ItemStack(IEContent.itemMaterial, 1, 8)),
				new IngredientStack("springSteel", 2),
				new IngredientStack("dyeGreen", 2)
		);
	}

	private static void addMetalPressBullet(Casing casing, IngredientStack stack, PressMolds mold, int energy)
	{
		MetalPressRecipe.addRecipe(IIContent.itemAmmoCasing.getStack(casing),
				stack, IIContent.itemPressMold.getStack(mold), energy);
	}

	public static void addFunctionalCircuits()
	{
		for(Circuits value : Circuits.values())
			BlueprintCraftingRecipe.addRecipe(value.tier.getName()+"_functional_circuits",
					IIContent.itemCircuit.getStack(value),
					new IngredientStack(value.tier.material), TOOL_CUTTERS
			);
	}

	public static void addSpringRecipes()
	{
		BlueprintCraftingRecipe.addRecipe("metal_springs",
				IIContent.itemMaterialSpring.getStack(MaterialsSpring.IRON, 2),
				new IngredientStack("plateIron", 1), TOOL_HAMMER
		);
		BlueprintCraftingRecipe.addRecipe("metal_springs",
				IIContent.itemMaterialSpring.getStack(MaterialsSpring.STEEL, 2),
				new IngredientStack("plateSteel", 1), TOOL_HAMMER
		);
		BlueprintCraftingRecipe.addRecipe("metal_springs",
				IIContent.itemMaterialSpring.getStack(MaterialsSpring.BRASS, 2),
				new IngredientStack("plateBrass", 1), TOOL_HAMMER
		);

	}

	public static void addHandWeaponRecipes(IForgeRegistry<IRecipe> recipeRegistry)
	{
		//IE Revolver Tweaks
		if(Overrides.changeRevolverProduction)
		{
			//TODO: 15.10.2023 change revolver to use iron instead of steel
		}

		//Crafting Components
		new PrecisionAssemblerRecipe(
				IIContent.itemMaterial.getStack(Materials.TUNGSTEN_GUN_BARREL),
				ItemStack.EMPTY,
				new IngredientStack[]{
						new IngredientStack("gunbarrelSteel"),
						new IngredientStack("dustTungsten"),
				},
				new String[]{"drill", "inserter", "welder"},
				new String[]{
						"drill work main",
						"inserter pick first", "inserter drop main",
						"welder work main", "drill work main"},
				32000,
				0.9f
		);

		//Industrial Rifle
		new PrecisionAssemblerRecipe(
				new ItemStack(IIContent.itemRifle),
				ItemStack.EMPTY,
				new IngredientStack[]{
						new IngredientStack("gunstockWood"),
						new IngredientStack("gunbarrelIron", 2),
						new IngredientStack(new ItemStack(IEContent.itemMaterial, 1, 8)),
						new IngredientStack("gunpartBasic"),
				},
				new String[]{"welder", "inserter"},
				new String[]{
						"inserter pick second", "inserter drop main", "inserter pick third", "inserter drop main", "welder work main",
						"inserter pick forth", "inserter drop main", "welder work main",
						"inserter pick first", "inserter drop main",

				},
				32000,
				1.2f
		).setName("precision_rifle");
	}

	public static void addMiscIERecipes()
	{
		//Cheaper treated planks
		new ChemicalBathRecipe(new ItemStack(IEContent.blockTreatedWood, 12),
				new IngredientStack("plankWood", 8),
				new FluidStack(IEContent.fluidCreosote, 1000),
				3200, 120, false
		);

		MetalPressRecipe.addRecipe(new ItemStack(IIContent.itemPrintedPage, 1, 0),
				new IngredientStack("paper"), new ItemStack(IEContent.itemMold, 1, 0), 600);

		ArcFurnaceRecipe.addRecipe(
				IIContent.itemMaterial.getStack(Materials.WHITE_PHOSPHORUS, 4),
				new IngredientStack("dustPhosphorus", 4),
				ItemStack.EMPTY,
				400, 512,
				"dustCoke"
		);
	}

	//Laggy, weird and wrong, but kinda universal
	public static void addWoodTableSawRecipes()
	{
		//Logs to planks
		CraftingManager.REGISTRY.forEach(iRecipe ->
				{
					if(Utils.compareToOreName(iRecipe.getRecipeOutput(), "plankWood"))
					{
						ItemStack out = iRecipe.getRecipeOutput().copy();
						out.setCount(Math.round(out.getCount()*1.5f));
						List<ItemStack> stacks = new ArrayList<>();
						for(Ingredient ingredient : iRecipe.getIngredients())
							Arrays.stream(ingredient.getMatchingStacks())
									.filter(stack -> Utils.compareToOreName(stack, "logWood"))
									.forEachOrdered(stacks::add);

						if(!stacks.isEmpty())
							new SawmillRecipe(out, new IngredientStack(stacks).setUseNBT(false),
									IIContent.itemMaterial.getStack(Materials.DUST_WOOD),
									Sawmill.torqueMin+2, 200, 1);
					}
				}
		);

		//Sticks from planks
		IngredientStack allPlanks = new IngredientStack("plankWood"); // Handles OreDict entries for any planks
		new SawmillRecipe(new ItemStack(Items.STICK, 3),
				allPlanks,
				IIContent.itemMaterial.getStack(Materials.DUST_WOOD),
				Sawmill.torqueMin, 100, 1);

		//Treated sticks from planks
		new SawmillRecipe(new ItemStack(IEContent.itemMaterial, 3, 0), // Treated sticks
				new IngredientStack(new ItemStack(IEContent.blockTreatedWood)), // Treated planks
				IIContent.itemMaterial.getStack(Materials.DUST_WOOD),
				Sawmill.torqueMin, 100, 1);

		//Crusher, logs to sawdust
		CrusherRecipe.addRecipe(IIContent.itemMaterial.getStack(Materials.DUST_WOOD, 2),
				new IngredientStack("logWood"), 4096);
		CrusherRecipe.addRecipe(IIContent.itemMaterial.getStack(Materials.DUST_WOOD),
				new IngredientStack("plankWood", 2), 3192);

		//Sawdust to pulp
		BottlingMachineRecipe.addRecipe(IIContent.itemMaterial.getStack(Materials.PULP_WOOD),
				new IngredientStack("dustWood"),
				new FluidStack(FluidRegistry.WATER, 250)
		);
		//Sawdust to treated pulp
		BottlingMachineRecipe.addRecipe(IIContent.itemMaterial.getStack(Materials.PULP_WOOD_TREATED),
				new IngredientStack("pulpWood"),
				new FluidStack(IEContent.fluidCreosote, 1000)
		);

		//Paper from pulp
		MetalPressRecipe.addRecipe(new ItemStack(Items.PAPER, 2, 0),
				new IngredientStack("pulpWood"),
				new ItemStack(IEContent.itemMold, 1, 0),
				100);
		//Artificial leather from treated pulp
		MetalPressRecipe.addRecipe(IIContent.itemMaterial.getStack(Materials.ARTIFICIAL_LEATHER),
				new IngredientStack("pulpWoodTreated"),
				new ItemStack(IEContent.itemMold, 1, 0),
				600);

		//Scorched blocks
		addScorchedWoodRecipe(new ItemStack(IIContent.blockCharredLog));
		for(PanelType type : IIContent.blockScorchedPanel.enumValues)
			addScorchedWoodRecipe(IIContent.blockScorchedPanel.getStack(type));
		for(SlabType type : IIContent.blockScorchedSlab.enumValues)
			if(type.fullBlock.isWood())
				addScorchedWoodRecipe(IIContent.blockScorchedSlab.getStack(type));
			else
				CrusherRecipe.addRecipe(IIContent.blockScorched.getStack(ScorchedType.SILT), IIContent.blockScorchedSlab.getIngredientStack(type, 1), 2024);
		for(ScorchedType type : IIContent.blockScorched.enumValues)
			if(type.isWood())
				addScorchedWoodRecipe(IIContent.blockScorched.getStack(type));
			else if(type!=ScorchedType.SILT)
				CrusherRecipe.addRecipe(IIContent.blockScorched.getStack(ScorchedType.SILT), IIContent.blockScorched.getIngredientStack(type, 1), 2024);
	}

	private static void addScorchedWoodRecipe(ItemStack stack)
	{
		CrusherRecipe.addRecipe(BlockIIScorched.getCokeDust(), new IngredientStack(stack), 2024)
				.addToSecondaryOutput(IIContent.itemMaterial.getStack(Materials.DUST_WOOD), 1f);
	}

	public static void addRotaryPowerRecipes()
	{

	}

	public static void addMinecartRecipes(IForgeRegistry<IRecipe> registry)
	{
		for(Minecarts value : Minecarts.values())
		{
			ItemStack block = value.stack.get();
			if(!block.isEmpty())
				registry.register(new RecipeMinecart(IIContent.itemMinecart.getStack(value), block)
						.setRegistryName(ImmersiveIntelligence.MODID, "minecart_"+value.getName()));
		}
	}

	public static void addSmallCrateRecipes(IForgeRegistry<IRecipe> registry)
	{
		RecipeCrateConversion.createCrateConversionRecipes(
				registry, "small_crate_wooden",
				new ItemStack(IEContent.blockWoodenDevice0, 1, BlockTypes_WoodenDevice0.CRATE.getMeta()),
				IIContent.blockSmallCrate.getStack(IIBlockTypes_SmallCrate.WOODEN_CRATE_BOX),
				IIContent.blockSmallCrate.getStack(IIBlockTypes_SmallCrate.WOODEN_CRATE_CUBE),
				IIContent.blockSmallCrate.getStack(IIBlockTypes_SmallCrate.WOODEN_CRATE_WIDE)
		);

		RecipeCrateConversion.createCrateConversionRecipes(
				registry, "small_crate_reinforced",
				new ItemStack(IEContent.blockWoodenDevice0, 1, BlockTypes_WoodenDevice0.REINFORCED_CRATE.getMeta()),
				IIContent.blockSmallCrate.getStack(IIBlockTypes_SmallCrate.REINFORCED_CRATE_BOX),
				IIContent.blockSmallCrate.getStack(IIBlockTypes_SmallCrate.REINFORCED_CRATE_CUBE),
				IIContent.blockSmallCrate.getStack(IIBlockTypes_SmallCrate.REINFORCED_CRATE_WIDE)
		);

		RecipeCrateConversion.createCrateConversionRecipes(
				registry, "small_crate_metal",
				IIContent.blockMetalDevice.getStack(IIBlockTypes_MetalDevice.METAL_CRATE),
				IIContent.blockSmallCrate.getStack(IIBlockTypes_SmallCrate.METAL_CRATE_BOX),
				IIContent.blockSmallCrate.getStack(IIBlockTypes_SmallCrate.METAL_CRATE_CUBE),
				IIContent.blockSmallCrate.getStack(IIBlockTypes_SmallCrate.METAL_CRATE_WIDE)
		);
	}

	public static void addRDXProductionRecipes()
	{
		FermenterRecipe.addRecipe(new FluidStack(IIContent.fluidAmmonia, 120), ItemStack.EMPTY,
				new IngredientStack("listAllMeatRaw"), 1600);
		FermenterRecipe.addRecipe(new FluidStack(IIContent.fluidAmmonia, 160), ItemStack.EMPTY,
				new ItemStack(Items.ROTTEN_FLESH), 1000);
	}


	public static void addConcreteRecipes()
	{
		MixerRecipe.addRecipe(new FluidStack(IIContent.fluidPanzerConcrete, 1000),
				new FluidStack(FluidRegistry.getFluid("concrete"), 1000), new Object[]{"dustSteel"}, 2400);
		MixerRecipe.addRecipe(new FluidStack(IIContent.fluidUberConcrete, 1000),
				new FluidStack(IIContent.fluidPanzerConcrete, 1000), new Object[]{"dustLead"}, 3600);

	}

	public static void addFillerRecipes()
	{
		//Sandbag
		new FillerRecipe(
				IIContent.itemMaterial.getStack(Materials.SANDBAG),
				new IngredientStack("fabricHemp"),
				new DustStack("sand", 50),
				100,
				2000
		).setName("sandbag");
		new FillerRecipe(
				IIContent.itemMaterial.getStack(Materials.SANDBAG),
				new IngredientStack("fabricHemp"),
				new DustStack("gravel", 40),
				80,
				2500
		).setName("sandbag_gravel");
		;
	}

	public static void addChemicalBathCleaningRecipes()
	{
		addBathingCleaningRecipe(
				new ItemStack(Blocks.WOOL, 1),
				new IngredientStack("wool"),
				1000, 256*200, 200, true, false, false
		);
		addBathingCleaningRecipe(
				new ItemStack(Blocks.GLASS, 1),
				new IngredientStack("blockGlass"),
				1000, 256*200, 200, true
		);
		addBathingCleaningRecipe(
				new ItemStack(Blocks.GLASS_PANE, 1),
				new IngredientStack("paneGlass"),
				1000, 256*200, 200, true
		);

		addBathingCleaningRecipe(
				new ItemStack(Items.BED, 1),
				new IngredientStack(new ItemStack(Items.BED, 1, OreDictionary.WILDCARD_VALUE)),
				2000,
				256*240, 240, true, false, false
		);

		addBathingCleaningRecipe(
				new ItemStack(Blocks.CARPET, 1),
				new IngredientStack(new ItemStack(Blocks.CARPET, 1, OreDictionary.WILDCARD_VALUE)),
				2000,
				256*240, 240, true, false, false
		);

		addBathingCleaningRecipe(
				new ItemStack(Blocks.HARDENED_CLAY, 1),
				new IngredientStack(new ItemStack(Blocks.STAINED_HARDENED_CLAY, 1, OreDictionary.WILDCARD_VALUE)),
				2000,
				256*200, 280, false, true, true
		);

		Block[] shulker_boxes = new Block[]{
				Blocks.ORANGE_SHULKER_BOX,
				Blocks.MAGENTA_SHULKER_BOX,
				Blocks.LIGHT_BLUE_SHULKER_BOX,
				Blocks.YELLOW_SHULKER_BOX,
				Blocks.LIME_SHULKER_BOX,
				Blocks.PINK_SHULKER_BOX,
				Blocks.GRAY_SHULKER_BOX,
				Blocks.SILVER_SHULKER_BOX,
				Blocks.CYAN_SHULKER_BOX,
				Blocks.BLUE_SHULKER_BOX,
				Blocks.BROWN_SHULKER_BOX,
				Blocks.GREEN_SHULKER_BOX,
				Blocks.RED_SHULKER_BOX
		};

		addBathingCleaningRecipe(
				new ItemStack(Blocks.PURPLE_SHULKER_BOX, 1),
				new IngredientStack(Arrays.stream(shulker_boxes).map(ItemStack::new).collect(Collectors.toList())),
				2000,
				256*120, 120, false, true, true
		);

		addBathingCleaningRecipe(
				new ItemStack(Items.BANNER, 1, 15),
				new IngredientStack(new ItemStack(Items.BANNER, 1, OreDictionary.WILDCARD_VALUE)),
				2000,
				256*160, 160, true, false, false
		);

		addBathingCleaningRecipe(
				IIContent.blockSheetmetal.getStack(Metals.TIN),
				new IngredientStack("paintedSheetmetalTin"),
				1000, 256*160, 160, true, false, false
		);
		addBathingCleaningRecipe(
				IIContent.blockMetalSlabs.getStack(Metals.TIN),
				new IngredientStack("slabPaintedSheetmetalTin"),
				500, 128*160, 160, true, false, false
		);

		//gray concrete cleaning recipe

		addBathingCleaningRecipe(//gray concrete
				IIContent.blockConcreteDecoration.getStack(ConcreteDecorations.CONCRETE_BRICKS),
				new IngredientStack(IIContent.blockConcreteDecoration.getStack(ConcreteDecorations.CONCRETE_BRICKS_GRAY)),
				1000,
				256*160, 160, true, false, false);

		addBathingCleaningRecipe(//gray panzer concrete
				IIContent.blockConcreteDecoration.getStack(ConcreteDecorations.STURDY_CONCRETE_BRICKS),
				new IngredientStack(IIContent.blockConcreteDecoration.getStack(ConcreteDecorations.STURDY_CONCRETE_BRICKS_GRAY)),
				1000,
				256*160, 160, true, false, false);

		addBathingCleaningRecipe(//gray uber concrete
				IIContent.blockConcreteDecoration.getStack(ConcreteDecorations.UBERCONCRETE),
				new IngredientStack(IIContent.blockConcreteDecoration.getStack(ConcreteDecorations.UBERCONCRETE_GRAY)),
				1000,
				256*160, 160, true, false, false);

/*		BathingRecipe.addRecipe(IIContent.blockConcreteDecoration.getStack(ConcreteDecorations.CONCRETE_BRICKS_GRAY),
				new IngredientStack(IIContent.blockConcreteDecoration.getStack(ConcreteDecorations.CONCRETE_BRICKS)),
				new FluidStack(FluidRegistry.getFluid("water"), 500), 1440, 280); **/

	}

	public static void addChemicalPainterRecipes()
	{
		//Vanilla Blocks
		new ChemicalPainterRecipe((rgb, stack) -> {
			//get closest approximated dye
			return new ItemStack(Blocks.WOOL, 1, rgb.getDyeColor().getMetadata());
		}, new IngredientStack(new ItemStack(Blocks.WOOL)), 256*240, 240, 125);

		new ChemicalPainterRecipe((rgb, stack) -> {
			//get closest approximated dye
			return new ItemStack(Blocks.CARPET, 1, rgb.getDyeColor().getMetadata());
		}, new IngredientStack(new ItemStack(Blocks.CARPET)), 256*240, 240, 50);

		new ChemicalPainterRecipe((rgb, stack) -> {
			//get closest approximated dye
			return new ItemStack(Blocks.STAINED_GLASS, 1, rgb.getDyeColor().getMetadata());
		}, new IngredientStack(new ItemStack(Blocks.GLASS)), 256*240, 240, 125);

		new ChemicalPainterRecipe((rgb, stack) -> {
			//get closest approximated dye
			return new ItemStack(Blocks.STAINED_GLASS_PANE, 1, rgb.getDyeColor().getMetadata());
		}, new IngredientStack(new ItemStack(Blocks.GLASS_PANE)), 256*240, 240, 125);

		new ChemicalPainterRecipe((rgb, stack) -> {
			//get closest approximated dye
			return new ItemStack(Blocks.STAINED_HARDENED_CLAY, 1, rgb.getDyeColor().getMetadata());
		}, new IngredientStack(new ItemStack(Blocks.HARDENED_CLAY)), 256*240, 240, 125);

		new ChemicalPainterRecipe((rgb, stack) -> {
			//get closest approximated dye
			return new ItemStack(Items.BED, 1, rgb.getDyeColor().getMetadata());
		}, new IngredientStack(new ItemStack(Items.BED)), 256*240, 240, 200);

		//Painted tin sheetmetal, based off the wool stuff in the chemical painter
		new ChemicalPainterRecipe((rgb, stack) ->
				IIContent.blockPaintedTinSheetmetal.getStack(PaintedColors.values()[rgb.getDyeColor().getMetadata()]),
				new IngredientStack(IIContent.blockSheetmetal.getStack(Metals.TIN)), 256*240, 240, 125);

		new ChemicalPainterRecipe((rgb, stack) ->
				IIContent.blockPaintedTinSheetmetalSlabs.getStack(PaintedColors.values()[rgb.getDyeColor().getMetadata()]),
				new IngredientStack(IIContent.blockMetalSlabs.getStack(Metals.TIN)), 128*240, 240, 63);

		//II / IE items
		new ChemicalPainterRecipe((rgb, stack) -> {
			IIContent.itemAdvancedPowerPack.setColor(stack, rgb.getPackedRGB());
			return stack;
		}, new IngredientStack(new ItemStack(IIContent.itemAdvancedPowerPack)), 512*340, 340, 2000);

		new ChemicalPainterRecipe((rgb, stack) -> {
			Items.LEATHER_HELMET.setColor(stack, rgb.getPackedRGB());
			return stack;
		}, new IngredientStack(NonNullList.from(ItemStack.EMPTY,
				new ItemStack(Items.LEATHER_HELMET),
				new ItemStack(Items.LEATHER_CHESTPLATE),
				new ItemStack(Items.LEATHER_LEGGINGS),
				new ItemStack(Items.LEATHER_BOOTS)
		)), 512*340, 340, 2000);

		new ChemicalPainterRecipe((rgb, stack) -> {
			IIContent.itemLightEngineerChestplate.setColor(stack, rgb.getPackedRGB());
			return stack;
		}, new IngredientStack(NonNullList.from(ItemStack.EMPTY,
				new ItemStack(IIContent.itemLightEngineerHelmet),
				new ItemStack(IIContent.itemLightEngineerChestplate),
				new ItemStack(IIContent.itemLightEngineerLeggings),
				new ItemStack(IIContent.itemLightEngineerBoots)
		)), 512*340, 340, 2000);

		for(IAmmoTypeItem<?, ?> bullet : AmmoRegistry.getAllAmmoItems())
		{
			int time = 100+(bullet.getCaliber()*40);
			ItemStack bulletStack = bullet.getAmmoStack(IIContent.ammoCoreIron,
					bullet.getAllowedCoreTypes()[0], bullet.getAllowedFuseTypes()[0]);
			new ChemicalPainterRecipe((rgb, stack) -> {
				ItemStack ret = bullet.setPaintColor(stack, rgb);
				ret.setCount(1);
				return ret;
			}, new IngredientStack(bulletStack).setUseNBT(false), bullet.getCaliber()*72*time, time, 50+(bullet.getCaliber()*25));
		}
	}

	private static void addBathingCleaningRecipe(ItemStack out, IngredientStack in, int amount, int energy, int time, boolean allowHFl)
	{
		addBathingCleaningRecipe(out, in, amount, energy, time, true, true, allowHFl);
	}

	private static void addBathingCleaningRecipe(ItemStack out, IngredientStack in, int amount, int energy, int time, boolean allowWater, boolean allowSulfuric, boolean allowHFl)
	{
		if(allowWater)
			new ChemicalBathRecipe(out, in, new FluidStack(FluidRegistry.WATER, amount), energy, time, true);
		if(allowSulfuric)
			new ChemicalBathRecipe(out, in, new FluidStack(IIContent.fluidSulfuricAcid, allowWater?amount/2: amount), allowWater?energy/2: energy, allowWater?time/2: time, true);
	}

	public static void addUpgradeRecipes()
	{
		//Effect Crates
		IIContent.UPGRADE_INSERTER
				.withCost(new IngredientStack(IIContent.itemPrecisionTool.getStack(PrecisionTools.INSERTER)))
				.withCost(new IngredientStack("scaffoldingSteel"))
				.withRequiredProgress(20000)
				.withProgressStages(12);

		//Sawmill
		IIContent.UPGRADE_SAW_UNREGULATOR
				.withCost(
						new IngredientStack(IIContent.itemMotorGear.getStack(MotorGear.STEEL)),
						new IngredientStack(new ItemStack(IEContent.itemMaterial, 1, 8)),
						new IngredientStack("stickSteel", 1)
				)
				.withRequiredProgress(32000);

		IIContent.UPGRADE_IMPROVED_GEARBOX
				.withCost(new IngredientStack(IIContent.itemMotorGear.getStack(MotorGear.TUNGSTEN, 2)))
				.withCost(new IngredientStack(new ItemStack(IEContent.itemMaterial, 1, 9)))
				.withCost(new IngredientStack(new ItemStack(IEContent.blockMetalDecoration0, 2, BlockTypes_MetalDecoration0.LIGHT_ENGINEERING.getMeta())))
				.withRequiredProgress(32000);

		//Printing Press
		IIContent.UPGRADE_PRESS_PUNCHTAPES
				.withRequiredProgress(32000);
		IIContent.UPGRADE_PRESS_BATCHING.withRequiredProgress(32000);
		IIContent.UPGRADE_PRESS_ENVELOPER.withRequiredProgress(32000);

		//Packer
		IIContent.UPGRADE_PACKER_FLUID
				.withCost(new IngredientStack(new ItemStack(IEContent.blockMetalDevice0, 1, BlockTypes_MetalDevice0.FLUID_PUMP.getMeta())))
				.withCost(new IngredientStack(new ItemStack(IEContent.blockMetalDevice0, 2, BlockTypes_MetalDevice0.BARREL.getMeta())))
				.withRequiredProgress(20000);

		IIContent.UPGRADE_PACKER_ENERGY
				.withCost(new IngredientStack(new ItemStack(IEContent.blockMetalDevice1, 1, BlockTypes_MetalDevice1.TESLA_COIL.getMeta())))
				.withCost(new IngredientStack(new ItemStack(IEContent.blockMetalDevice0, 2, BlockTypes_MetalDevice0.CAPACITOR_MV.getMeta())))
				.withRequiredProgress(20000);

		IIContent.UPGRADE_PACKER_RAILWAY
				.withCost(new IngredientStack("gravel", 3))
				.withCost(new IngredientStack("rail", 3))
				.withRequiredProgress(40000);

		IIContent.UPGRADE_PACKER_NAMING
				.withCost(new IngredientStack("circuitBasic", 2))
				.withRequiredProgress(20000);

		//Radar
		IIContent.UPGRADE_RADIO_LOCATORS
				.withCost(new IngredientStack("plateSteel", 4))
				.withCost(new IngredientStack(new ItemStack(IIContent.itemRadioTuner, 2, 1)))
				.withCost(new IngredientStack(new ItemStack(IIContent.itemDataWireCoil, 10, 0)))
				.withRequiredProgress(250000);

		//Gates
		IIContent.UPGRADE_REDSTONE_ACTIVATION
				.withCost(new IngredientStack(new ItemStack(IEContent.blockMetalDecoration0, 2, BlockTypes_MetalDecoration0.LIGHT_ENGINEERING.getMeta())))
				.withCost(new IngredientStack(new ItemStack(IEContent.blockMetalDecoration0, 1, BlockTypes_MetalDecoration0.RS_ENGINEERING.getMeta())))
				.withCost(new IngredientStack(new ItemStack(IEContent.itemWireCoil, 1, WireType.REDSTONE.getWireCoil().getMetadata())))
				.withRequiredProgress(20000);
		IIContent.UPGRADE_RAZOR_WIRE
				.withCost(new IngredientStack(new ItemStack(IEContent.blockMetalDecoration2, 6, BlockTypes_MetalDecoration2.RAZOR_WIRE.getMeta())))
				.withRequiredProgress(20000);

		//Weapons - Basic Tier
		IIContent.UPGRADE_EMPLACEMENT_WEAPON_MACHINEGUN
				.withCost(new IngredientStack(new ItemStack(IIContent.blockSandbags, 4))) //Sandbags
				.withCost(new IngredientStack(new ItemStack(IIContent.itemMachinegun, 2)))
				.withCost(new IngredientStack(new ItemStack(IIContent.blockMetalDevice, 2, IIBlockTypes_MetalDevice.AMMUNITION_CRATE.getMeta())))
				.withCost(new IngredientStack("opticsBasic", 2))
				.withRequiredProgress(40000);

		IIContent.UPGRADE_EMPLACEMENT_WEAPON_IROBSERVER
				.withCost(new IngredientStack("lensInfrared", 1))
				.withCost(new IngredientStack("lens", 1))
				.withCost(new IngredientStack("blockSteel", 2))
				.withCost(new IngredientStack(new ItemStack(IEContent.blockMetalDecoration0, 2, BlockTypes_MetalDecoration0.LIGHT_ENGINEERING.getMeta())))
				.withCost(new IngredientStack("opticsBasic", 2))
				.withRequiredProgress(40000);

		//Weapons - Advanced Tier
		IIContent.UPGRADE_EMPLACEMENT_WEAPON_AUTOCANNON
				.withCost(new IngredientStack(new ItemStack(IEContent.itemMaterial, 4, 14)))
				.withCost(new IngredientStack("blockSteel", 2))
				.withCost(new IngredientStack("gunpartAdvanced", 2))
				.withCost(new IngredientStack(new ItemStack(IIContent.blockMetalDevice, 1, IIBlockTypes_MetalDevice.AMMUNITION_CRATE.getMeta())))
				.withCost(new IngredientStack("opticsAdvanced", 6))
				.withRequiredProgress(80000);

		IIContent.UPGRADE_EMPLACEMENT_WEAPON_HEAVY_CHEMTHROWER
				.withCost(new IngredientStack(new ItemStack(IEContent.blockMetalDevice0, 2, BlockTypes_MetalDevice0.FLUID_PLACER.getMeta())))
				.withCost(new IngredientStack(new ItemStack(IEContent.blockMetalDevice1, 4, BlockTypes_MetalDevice1.FLUID_PIPE.getMeta())))
				.withCost(new IngredientStack(new ItemStack(IEContent.itemMaterial, 2, 14)))
				.withCost(new IngredientStack("blockSteel", 1))
				.withCost(new IngredientStack("opticsAdvanced", 6))
				.withRequiredProgress(80000);

		IIContent.UPGRADE_EMPLACEMENT_WEAPON_HEAVY_RAILGUN
				.withCost(new IngredientStack(new ItemStack(IEContent.blockMetalDevice0, 2, BlockTypes_MetalDevice0.CAPACITOR_HV.getMeta())))
				.withCost(new IngredientStack(new ItemStack(IEContent.blockMetalDecoration0, 1, BlockTypes_MetalDecoration0.COIL_HV.getMeta())))
				.withCost(new IngredientStack("blockSteel", 1))
				.withCost(new IngredientStack(new ItemStack(IEContent.itemMaterial, 2, 9)))
				.withCost(new IngredientStack(new ItemStack(IIContent.blockMetalDevice, 1, IIBlockTypes_MetalDevice.AMMUNITION_CRATE.getMeta())))
				.withCost(new IngredientStack("opticsAdvanced", 1))
				.withRequiredProgress(80000);

		IIContent.UPGRADE_EMPLACEMENT_WEAPON_TESLA
				.withCost(new IngredientStack(new ItemStack(IEContent.blockMetalDevice0, 8, BlockTypes_MetalDevice0.CAPACITOR_HV.getMeta())))
				.withCost(new IngredientStack(new ItemStack(IEContent.blockMetalDecoration0, 8, BlockTypes_MetalDecoration0.COIL_HV.getMeta())))
				.withRequiredProgress(120000);

		IIContent.UPGRADE_EMPLACEMENT_SPOTLIGHT_TOWER
				.withCost(new IngredientStack(new ItemStack(IEContent.blockMetalDevice0, 2, BlockTypes_MetalDevice0.CAPACITOR_HV.getMeta())))
				.withCost(new IngredientStack(new ItemStack(IEContent.blockMetalDecoration1, 5, BlockTypes_MetalDecoration1.STEEL_SCAFFOLDING_0.getMeta())))
				.withCost(new IngredientStack(IIContent.blockDataConnector.getStack(IIBlockTypes_Connector.PROGRAMMABLE_SPEAKER)))
				.withCost(new IngredientStack(new ItemStack(IEContent.blockMetalDevice1, 1, BlockTypes_MetalDevice1.FLOODLIGHT.getMeta())))
				.withCost(new IngredientStack("opticsAdvanced", 1))
				.withCost(new IngredientStack(new ItemStack(IEContent.itemWireCoil, 5, 0)))
				.withRequiredProgress(80000);

		IIContent.UPGRADE_EMPLACEMENT_SEARCHLIGHT
				.withCost(new IngredientStack(new ItemStack(IEContent.blockMetalDevice0, 1, BlockTypes_MetalDevice0.CAPACITOR_HV.getMeta())))
				.withCost(new IngredientStack(new ItemStack(IEContent.blockMetalDecoration1, 2, BlockTypes_MetalDecoration1.STEEL_SCAFFOLDING_0.getMeta())))
				.withCost(new IngredientStack(new ItemStack(IEContent.blockSheetmetal, 4, 8)))
				.withCost(new IngredientStack(new ItemStack(IEContent.blockSheetmetal, 1, 3)))
				.withCost(new IngredientStack(new ItemStack(IEContent.itemGraphiteElectrode, 1)))
				.withCost(new IngredientStack("opticsAdvanced", 1))
				.withRequiredProgress(80000);

		IIContent.UPGRADE_EMPLACEMENT_WEAPON_MORTAR
				.withCost(new IngredientStack(new ItemStack(IEContent.itemMaterial, 2, 9)))
				.withCost(new IngredientStack(new ItemStack(IIContent.itemMortar, 1)))
				.withCost(new IngredientStack("opticsAdvanced", 2))
				.withCost(new IngredientStack(new ItemStack(IEContent.blockMetalDecoration1, 2, BlockTypes_MetalDecoration1.STEEL_SCAFFOLDING_0.getMeta())))
				.withCost(new IngredientStack(new ItemStack(IEContent.itemWireCoil, 2, 1)))
				.withRequiredProgress(160000);

		IIContent.UPGRADE_EMPLACEMENT_WEAPON_LIGHT_HOWITZER
				.withCost(new IngredientStack((new ItemStack(IEContent.blockMetalDecoration0, 1, BlockTypes_MetalDecoration0.HEAVY_ENGINEERING.getMeta()))))
				.withCost(new IngredientStack(new ItemStack(IEContent.blockStorage, 2, BlockTypes_MetalsIE.STEEL.getMeta())))
				.withCost(new IngredientStack(new ItemStack(IEContent.blockSheetmetal, 4, BlockTypes_MetalsAll.STEEL.getMeta())))
				.withCost(new IngredientStack("opticsAdvanced", 2))
				.withCost(new IngredientStack(new ItemStack(IEContent.itemWireCoil, 2, 1)))
				.withRequiredProgress(160000);

		IIContent.UPGRADE_EMPLACEMENT_WEAPON_MLRS
				.withCost(new IngredientStack(new ItemStack(IEContent.blockSheetmetal, 6, BlockTypes_MetalsAll.STEEL.getMeta())))
				.withCost(new IngredientStack(new ItemStack(IEContent.blockMetalDecoration0, 2, BlockTypes_MetalDecoration0.LIGHT_ENGINEERING.getMeta())))
				.withCost(new IngredientStack(new ItemStack(IEContent.itemWireCoil, 4, 4)))
				.withCost(new IngredientStack("opticsAdvanced", 2))
				.withCost(new IngredientStack(new ItemStack(IEContent.itemMaterial, 2, 9)))
				.withRequiredProgress(160000);

		IIContent.UPGRADE_EMPLACEMENT_WEAPON_GUIDED_MISSILE_LAUNCHER
				.withCost(new IngredientStack(new ItemStack(IEContent.blockMetalDecoration1, 4, BlockTypes_MetalDecoration1.STEEL_SCAFFOLDING_0.getMeta())))
				.withCost(new IngredientStack(new ItemStack(IIContent.blockDataConnector, 1, IIBlockTypes_Connector.INSERTER.getMeta())))
				.withCost(new IngredientStack("opticsBasic", 1))
				.withCost(new IngredientStack("opticsAdvanced", 2))
				.withCost(new IngredientStack(new ItemStack(IIContent.blockMetalDecoration, 1, IIBlockTypes_MetalDecoration.COIL_DATA.getMeta())))
				.withRequiredProgress(160000);

		//Weapons - Processor Tier
		IIContent.UPGRADE_EMPLACEMENT_WEAPON_CPDS
				.withCost(new IngredientStack(new ItemStack(IEContent.itemMaterial, 8, 14)))
				.withCost(new IngredientStack(new ItemStack(IIContent.itemMaterial, 2, 14)))
				.withCost(new IngredientStack(new ItemStack(IIContent.itemMaterial, 4, 39)))
				.withCost(new IngredientStack("blockSteel", 3))
				.withCost(new IngredientStack("opticsAdvanced", 3))
				.withCost(new IngredientStack("circuitProcessor", 4))
				.withRequiredProgress(300000);

	}

	public static void addSmeltingRecipes()
	{
		FurnaceRecipes.instance().addSmeltingRecipe(
				IIContent.itemMaterialDust.getStack(MaterialsDust.RARE_EARTH_BLEND),
				IIContent.itemMaterialIngot.getStack(MaterialsIngot.MAGNET),
				0.5F);

		FurnaceRecipes.instance().addSmeltingRecipe(
				IIContent.blockOre.getStack(Ores.ZINC),
				IIContent.itemMaterialIngot.getStack(MaterialsIngot.ZINC),
				0.5F);

		FurnaceRecipes.instance().addSmeltingRecipe(
				IIContent.itemMaterialDust.getStack(MaterialsDust.ZINC),
				IIContent.itemMaterialIngot.getStack(MaterialsIngot.ZINC),
				0.5F);

		FurnaceRecipes.instance().addSmeltingRecipe(
				IIContent.blockOre.getStack(Ores.TIN),
				IIContent.itemMaterialIngot.getStack(MaterialsIngot.TIN),
				0.5F);

		FurnaceRecipes.instance().addSmeltingRecipe(
				IIContent.itemMaterialDust.getStack(MaterialsDust.TIN),
				IIContent.itemMaterialIngot.getStack(MaterialsIngot.TIN),
				0.5F);

		FurnaceRecipes.instance().addSmeltingRecipe(
				IIContent.itemMaterialDust.getStack(MaterialsDust.BRASS),
				IIContent.itemMaterialIngot.getStack(MaterialsIngot.BRASS),
				0.5F);

		if(IIConfig.smeltableTungsten)
		{
			FurnaceRecipes.instance().addSmeltingRecipe(
					IIContent.blockOre.getStack(Ores.TUNGSTEN),
					IIContent.itemMaterialIngot.getStack(MaterialsIngot.TUNGSTEN),
					0.5F);

			FurnaceRecipes.instance().addSmeltingRecipe(
					IIContent.itemMaterialDust.getStack(MaterialsDust.TUNGSTEN),
					IIContent.itemMaterialIngot.getStack(MaterialsIngot.TUNGSTEN),
					0.5F);
		}
	}

	public static void addArcFurnaceRecyclingRecipes()
	{
		ArcFurnaceRecipe.allowItemForRecycling(new ItemStack(IIContent.itemDrillhead, 1, OreDictionary.WILDCARD_VALUE));
		ArcFurnaceRecipe.allowItemForRecycling(new ItemStack(IIContent.itemSawblade, 1, OreDictionary.WILDCARD_VALUE));

		ArcFurnaceRecipe.allowItemForRecycling(new ItemStack(IIContent.blockMetalDecoration, 1, OreDictionary.WILDCARD_VALUE));
		ArcFurnaceRecipe.allowItemForRecycling(new ItemStack(IIContent.blockMetalDevice, 1, OreDictionary.WILDCARD_VALUE));
		ArcFurnaceRecipe.allowItemForRecycling(new ItemStack(IIContent.blockMetalFortification, 1, OreDictionary.WILDCARD_VALUE));
		ArcFurnaceRecipe.allowItemForRecycling(new ItemStack(IIContent.blockMetalFortification1, 1, OreDictionary.WILDCARD_VALUE));

	}

	public static void addAmmunitionCasingRecipes()
	{
		new FillerRecipe(IIContent.itemAmmoHeavyArtillery, 160, 160*1024);
		new FillerRecipe(IIContent.itemAmmoMediumArtillery, 150, 150*720);
		new FillerRecipe(IIContent.itemAmmoLightArtillery, 140, 140*512);
		new FillerRecipe(IIContent.itemAmmoMortar, 140, 140*384);
		new FillerRecipe(IIContent.itemAmmoLightGun, 130, 140*384);
		new FillerRecipe(IIContent.itemAmmoAutocannon, 80, 140*256);
		new FillerRecipe(IIContent.itemAmmoMachinegun, 60, 140*128);
		new FillerRecipe(IIContent.itemAmmoAssaultRifle, 55, 55*128);
		new FillerRecipe(IIContent.itemAmmoSubmachinegun, 50, 50*128);
		new FillerRecipe(IIContent.itemAmmoRevolver, 50, 50*128);

		//Projectiles
		int time;
		for(ItemIIAmmoBase<?> item : new ItemIIAmmoBase[]{IIContent.itemAmmoHeavyArtillery, IIContent.itemAmmoMediumArtillery, IIContent.itemAmmoLightArtillery,
				IIContent.itemAmmoLightGun, IIContent.itemAmmoMortar,
				IIContent.itemAmmoAutocannon,
				IIContent.itemAmmoMachinegun, IIContent.itemAmmoAssaultRifle, IIContent.itemAmmoSubmachinegun})
		{
			ItemStack casingStack = item.getCasingStack(1);
			ItemNBTHelper.setBoolean(casingStack, "ii_FilledCasing", true);

			time = (item.getCaliber() > 3?140: 70)+(25*Math.max(0, item.getCaliber()-1));
			new AmmunitionAssemblerRecipe(
					(core, casing) -> {
						ItemStack stack = item.getStack(AmmoParts.BULLET);
						stack.deserializeNBT(core.serializeNBT());
						return stack;
					},
					new IngredientStack(item.getAmmoCoreStack(IIContent.ammoCoreBrass, item.getAllowedCoreTypes()[0])),
					new IngredientStack(casingStack).setUseNBT(true),
					time*128*item.getCaliber(),
					time
			);
		}

		//Revolver bullets require a special "bullet" key
		ItemStack revolverCasingStack = IIContent.itemAmmoRevolver.getCasingStack(1);
		time = 70;
		ItemNBTHelper.setBoolean(revolverCasingStack, "ii_FilledCasing", true);
		new AmmunitionAssemblerRecipe(
				(core, casing) -> {
					AmmoCore ammoCore = IIContent.itemAmmoRevolver.getCore(core);
					CoreType coreType = IIContent.itemAmmoRevolver.getCoreType(core);
					FuseType fuse = IIContent.itemAmmoRevolver.getFuseType(core);
					return IIContent.itemAmmoRevolver.getAmmoStack(ammoCore, coreType, fuse);
				},
				new IngredientStack(IIContent.itemAmmoRevolver.getAmmoCoreStack(IIContent.ammoCoreBrass,
						IIContent.itemAmmoRevolver.getAllowedCoreTypes()[0])),
				new IngredientStack(revolverCasingStack).setUseNBT(true),
				time*128, time
		);

		//IIContent.itemAmmoRocketHeavy not included, as it's too big for the Ammunition Assembler
		for(ItemIIAmmoBase<?> item : new ItemIIAmmoBase[]{IIContent.itemAmmoRocketLight, IIContent.itemAmmoGuidedMissile})
		{
			assert item!=null;
			ItemStack casingStack = item.getCasingStack(1);
			ItemStack filledCasingStack = casingStack.copy();
			ItemNBTHelper.setBoolean(filledCasingStack, "ii_FilledRocket", true);
			BottlingMachineRecipe.addRecipe(filledCasingStack, new IngredientStack(casingStack).setUseNBT(true),
					new FluidStack(IIContent.fluidRocketPropellant, 500));
			time = 140+(25*Math.max(0, item.getCaliber()-1));
			new AmmunitionAssemblerRecipe(
					(core, casing) -> {
						ItemStack stack = item.getStack(AmmoParts.BULLET);
						stack.deserializeNBT(core.serializeNBT());
						return stack;
					},
					new IngredientStack(item.getAmmoCoreStack(IIContent.ammoCoreBrass, item.getAllowedCoreTypes()[0])),
					new IngredientStack(filledCasingStack).setUseNBT(true),
					time*128*item.getCaliber(),
					time
			);
		}

		//Explosives and Mines
		for(Item item : new Item[]{IIContent.blockTripmine.itemBlock, IIContent.blockTellermine.itemBlock, IIContent.blockRadioExplosives.itemBlock, IIContent.itemNavalMine})
		{
			assert item!=null;
			IAmmoTypeItem<?, ?> bullet = (IAmmoTypeItem<?, ?>)item;

			new AmmunitionAssemblerRecipe(
					(core, casing) -> {
						ItemStack stack = new ItemStack(item, 1, IIBlockTypes_Mine.MAIN.getMeta());
						stack.deserializeNBT(core.serializeNBT());
						return stack;
					},
					new IngredientStack(bullet.getAmmoCoreStack(IIContent.ammoCoreBrass, bullet.getAllowedCoreTypes()[0])),
					new IngredientStack(bullet.getCasingStack(1)).setUseNBT(true),
					512*480,
					480
			);
		}

		//Grenades
		new AmmunitionAssemblerRecipe(
				(core, casing) -> {

					ItemStack stack = IIContent.itemGrenade.getStack(AmmoParts.BULLET);
					stack.deserializeNBT(core.serializeNBT());
					return stack;
				},
				new IngredientStack(IIContent.itemGrenade.getAmmoCoreStack(IIContent.ammoCoreBrass, IIContent.itemGrenade.getAllowedCoreTypes()[0])),
				new IngredientStack("stickTreatedWood"), 384*480, 480
		);

		new AmmunitionAssemblerRecipe(
				(core, casing) -> {
					ItemStack stack = IIContent.itemRailgunGrenade.getStack(AmmoParts.BULLET);
					stack.deserializeNBT(core.serializeNBT());
					return stack;
				},
				new IngredientStack(IIContent.itemRailgunGrenade.getAmmoCoreStack(IIContent.ammoCoreBrass, IIContent.itemRailgunGrenade.getAllowedCoreTypes()[0])),
				new IngredientStack("stickSteel"), 384*480, 540
		);

		//Advanced Ammunition

	}

	public static void addRubberRecipes()
	{
		for(VulcanizerMolds mold : VulcanizerMolds.values())
			BlueprintCraftingRecipe.addRecipe("vulcanizer_molds",
					IIContent.itemVulcanizerMold.getStack(mold),
					new IngredientStack("plateSteel", 8),
					TOOL_CUTTERS);

		MetalPressRecipe.addRecipe(IIContent.itemMaterialPlate.getStack(MaterialsPlate.RUBBER_RAW),
				new IngredientStack("rubberRaw"),
				ApiUtils.createComparableItemStack(new ItemStack(IEContent.itemMold, 1, 0), false),
				2400
		);

		//Motor belts
		new VulcanizerRecipe(IIContent.itemMaterial.getStack(Materials.RUBBER_BELT, 4),
				IIContent.itemVulcanizerMold.getComparableStack(VulcanizerMolds.BELT),
				new IngredientStack("plateRubberRaw", 10),
				new IngredientStack("dustVulcanizationCompound", 3),
				new IngredientStack("dustSulfur", 2),
				24000, VulcanizerRecipe.MODEL_BELT
		).setName("rubber_belts");

		new VulcanizerRecipe(IIContent.itemMaterial.getStack(Materials.RUBBER_TIRE, 3),
				IIContent.itemVulcanizerMold.getComparableStack(VulcanizerMolds.TIRE),
				new IngredientStack("plateRubberRaw", 10),
				new IngredientStack("dustVulcanizationCompound", 8),
				new IngredientStack("dustSulfur", 3),
				32000, VulcanizerRecipe.MODEL_TIRE
		).setName("rubber_tires");

		//Rubber is a slow pace industry ^^
		//Unless you build lots of coagulators, that is
		new CoagulatorRecipe(
				IIContent.itemMaterial.getStack(Materials.NATURAL_RUBBER, 8),
				new FluidStack(IIContent.fluidLatex, 5500),
				new FluidStack(IIContent.fluidFormicAcid, 500),
				24000,
				400,
				2400
		).setName("rubber");

	}

	public static void addMetalPressRecipes()
	{
		for(PressMolds value : PressMolds.values())
			BlueprintCraftingRecipe.addRecipe("ammo_molds",
					IIContent.itemPressMold.getStack(value),
					new IngredientStack("plateSteel", 5),
					TOOL_CUTTERS
			);

		MetalPressRecipe.addRecipe(IIContent.itemMaterialSpring.getStack(MaterialsSpring.SOLDER, 2),
				IIContent.itemMaterial.getIngredientStack(Materials.SOLDER_INGOT, 1),
				new ItemStack(IEContent.itemMold, 1, 4),
				2400);
	}

	public static void addDuraluminiumRecipes()
	{
		// TODO: 07.11.2021 drones ^^

		//Not realistic at all, but it's an advanced material, hence the time and energy required
		ArcFurnaceRecipe.addRecipe(IIContent.itemMaterialIngot.getStack(MaterialsIngot.DURALUMINIUM, 6),
				new IngredientStack("ingotAluminum", 6),
				new ItemStack(Items.IRON_NUGGET),
				600, 640,
				"ingotCopper", "ingotZinc", "ingotIron", "ingotSilicon"
		);

		ArcFurnaceRecipe.addRecipe(IIContent.itemMaterialIngot.getStack(MaterialsIngot.DURALUMINIUM, 6),
				new IngredientStack("dustAluminum", 6),
				new ItemStack(Items.IRON_NUGGET),
				600, 640,
				"dustCopper", "dustZinc", "dustIron", "dustSilicon"
		);
	}

	public static void addSolderRecipes()
	{

		AlloyRecipe.addRecipe(IIContent.itemMaterial.getStack(Materials.SOLDER_INGOT),
				new IngredientStack("ingotLead"),
				new IngredientStack("ingotTin"),
				200
		);
		AlloyRecipe.addRecipe(IIContent.itemMaterial.getStack(Materials.SOLDER_INGOT),
				new IngredientStack("dustLead"),
				new IngredientStack("dustTin"),
				200
		);
		AlloyRecipe.addRecipe(IIContent.itemMaterial.getStack(Materials.SOLDER_INGOT, 2),
				new IngredientStack("ingotSilver"),
				new IngredientStack("ingotTin"),
				200
		);
		AlloyRecipe.addRecipe(IIContent.itemMaterial.getStack(Materials.SOLDER_INGOT, 2),
				new IngredientStack("dustSilver"),
				new IngredientStack("dustTin"),
				200
		);
	}

	public static void addStainlessRecipies()
	{
		ArcFurnaceRecipe.addRecipe(IIContent.itemMaterialIngot.getStack(MaterialsIngot.STAINLESS_STEEL, 8),
				new IngredientStack("ingotSteel", 5),
				new ItemStack(IEContent.itemMetal, 1, 28),
				600, 640,
				new IngredientStack("ingotNickel"), new IngredientStack("ingotChromium", 2)
		);

		ArcFurnaceRecipe.addRecipe(IIContent.itemMaterialIngot.getStack(MaterialsIngot.STAINLESS_STEEL, 8),
				new IngredientStack("dustSteel", 5),
				new ItemStack(IEContent.itemMetal, 1, 28),
				600, 640,
				new IngredientStack("dustNickel"), new IngredientStack("dustChromium", 2)
		);
	}

	public static void addPackerHandling()
	{
		//Items

		final ItemStack[] crates = new ItemStack[]{
				new ItemStack(IEContent.blockWoodenDevice0, 1, BlockTypes_WoodenDevice0.CRATE.getMeta()),
				new ItemStack(IEContent.blockWoodenDevice0, 1, BlockTypes_WoodenDevice0.REINFORCED_CRATE.getMeta()),
				new ItemStack(IIContent.blockMetalDevice, 1, IIBlockTypes_MetalDevice.METAL_CRATE.getMeta()),

				new ItemStack(IIContent.blockSmallCrate, 1, 0),
				new ItemStack(IIContent.blockSmallCrate, 1, 1),
				new ItemStack(IIContent.blockSmallCrate, 1, 2),
				new ItemStack(IIContent.blockSmallCrate, 1, 3),
				new ItemStack(IIContent.blockSmallCrate, 1, 4),
				new ItemStack(IIContent.blockSmallCrate, 1, 5),
		};

		PackerHandler.registerItem(
				stack -> Arrays.stream(crates).anyMatch(s -> s.isItemEqual(stack)),
				stack -> new ItemStackHandler(Utils.readInventory(ItemNBTHelper.getTag(stack).getTagList("inventory", 10), 27))
				{
					final ItemStack ss = stack;

					@Override
					public boolean isItemValid(int slot, @Nonnull ItemStack stack)
					{
						return IEApi.isAllowedInCrate(stack);
					}

					@Nonnull
					@Override
					public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate)
					{
						if(!isItemValid(slot, stack))
							return stack;
						return super.insertItem(slot, stack, simulate);
					}

					@Override
					protected void onContentsChanged(int slot)
					{
						super.onContentsChanged(slot);
						ItemNBTHelper.getTag(ss).setTag("inventory", Utils.writeInventory(this.stacks));
					}
				}
		);

		final ItemStack[] shulkerBoxes = new ItemStack[]{
				new ItemStack(Blocks.WHITE_SHULKER_BOX),
				new ItemStack(Blocks.ORANGE_SHULKER_BOX),
				new ItemStack(Blocks.MAGENTA_SHULKER_BOX),
				new ItemStack(Blocks.LIGHT_BLUE_SHULKER_BOX),
				new ItemStack(Blocks.YELLOW_SHULKER_BOX),
				new ItemStack(Blocks.LIME_SHULKER_BOX),
				new ItemStack(Blocks.PINK_SHULKER_BOX),
				new ItemStack(Blocks.GRAY_SHULKER_BOX),
				new ItemStack(Blocks.SILVER_SHULKER_BOX),
				new ItemStack(Blocks.CYAN_SHULKER_BOX),
				new ItemStack(Blocks.PURPLE_SHULKER_BOX),
				new ItemStack(Blocks.BLUE_SHULKER_BOX),
				new ItemStack(Blocks.BROWN_SHULKER_BOX),
				new ItemStack(Blocks.GREEN_SHULKER_BOX),
				new ItemStack(Blocks.RED_SHULKER_BOX)
		};

		PackerHandler.registerItem(
				stack -> Arrays.stream(shulkerBoxes).anyMatch(s -> s.isItemEqual(stack)),
				stack -> new ItemStackHandler(Utils.readInventory(ItemNBTHelper.getTag(stack).getCompoundTag("BlockEntityTag").getTagList("Items", 10), 27))
				{
					final ItemStack ss = stack;

					@Override
					public boolean isItemValid(int slot, @Nonnull ItemStack stack)
					{
						return !(Block.getBlockFromItem(stack.getItem()) instanceof BlockShulkerBox);
					}

					@Nonnull
					@Override
					public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate)
					{
						if(!isItemValid(slot, stack))
							return stack;
						return super.insertItem(slot, stack, simulate);
					}

					@Override
					protected void onContentsChanged(int slot)
					{
						super.onContentsChanged(slot);
						NBTTagCompound tag = ItemNBTHelper.getTagCompound(stack, "BlockEntityTag");
						tag.setTag("Items", Utils.writeInventory(this.stacks));
						ItemNBTHelper.setTagCompound(ss, "BlockEntityTag", tag);
					}
				}
		);

		PackerHandler.registerItem(
				stack -> stack.getItem()==IIContent.itemBulletMagazine,
				stack -> new ItemStackHandler(IIContent.itemBulletMagazine.readInventory(stack))
				{
					final ItemStack ss = stack;

					@Override
					public boolean isItemValid(int slot, @Nonnull ItemStack stack)
					{
						Item item = stack.getItem();
						return item==IIContent.itemBulletMagazine.stackToSub(ss).ammo
								&&!((IAmmoTypeItem<?, ?>)item).isBulletCore(stack);
					}

					@Nonnull
					@Override
					public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate)
					{
						if(!isItemValid(slot, stack))
							return stack;
						return super.insertItem(slot, stack, simulate);
					}

					@Override
					public int getSlotLimit(int slot)
					{
						return 1;
					}

					@Override
					protected void onContentsChanged(int slot)
					{
						super.onContentsChanged(slot);
						IIContent.itemBulletMagazine.writeInventory(ss, stacks);
					}
				}
		);


		PackerHandler.registerItem(
				stack -> stack.hasCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null),
				stack -> stack.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null)
		);

		//Fluids

		final ItemStack[] barrels = new ItemStack[]{
				new ItemStack(IEContent.blockWoodenDevice0, 1, BlockTypes_WoodenDevice0.BARREL.getMeta()),
				new ItemStack(IEContent.blockMetalDevice0, 1, BlockTypes_MetalDevice0.BARREL.getMeta())
		};

		PackerHandler.registerFluid(
				stack -> Arrays.stream(barrels).anyMatch(s -> s.isItemEqual(stack)),
				stack -> new FluidHandlerItemStack(stack, 12000)
				{
					@Nullable
					@Override
					public FluidStack getFluid()
					{
						NBTTagCompound tagCompound = container.getTagCompound();
						if(tagCompound==null||!tagCompound.hasKey("tank"))
							return null;
						return FluidStack.loadFluidStackFromNBT(tagCompound.getCompoundTag("tank"));
					}

					@Override
					protected void setFluid(FluidStack fluid)
					{
						if(!container.hasTagCompound())
							container.setTagCompound(new NBTTagCompound());

						NBTTagCompound fluidTag = new NBTTagCompound();
						fluid.writeToNBT(fluidTag);
						container.getTagCompound().setTag("tank", fluidTag);
					}

					@Override
					protected void setContainerToEmpty()
					{
						container.getTagCompound().removeTag("tank");
					}
				}
		);

		PackerHandler.registerFluid(
				stack -> stack.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_ITEM_CAPABILITY, null),
				stack -> stack.getCapability(CapabilityFluidHandler.FLUID_HANDLER_ITEM_CAPABILITY, null)
		);

		final ItemStack[] capacitors = new ItemStack[]{
				new ItemStack(IEContent.blockMetalDevice0, 1, BlockTypes_MetalDevice0.CAPACITOR_LV.getMeta()),
				new ItemStack(IEContent.blockMetalDevice0, 1, BlockTypes_MetalDevice0.CAPACITOR_MV.getMeta()),
				new ItemStack(IEContent.blockMetalDevice0, 1, BlockTypes_MetalDevice0.CAPACITOR_HV.getMeta()),
				new ItemStack(IEContent.blockMetalDevice0, 1, BlockTypes_MetalDevice0.CAPACITOR_CREATIVE.getMeta())
		};

		PackerHandler.registerEnergy(
				stack -> capacitors[0].isItemEqual(stack),
				stack -> new CapacitorChargeHandler(stack, Machines.capacitorLV_storage)
		);

		PackerHandler.registerEnergy(
				stack -> capacitors[1].isItemEqual(stack),
				stack -> new CapacitorChargeHandler(stack, Machines.capacitorMV_storage)
		);

		PackerHandler.registerEnergy(
				stack -> capacitors[2].isItemEqual(stack),
				stack -> new CapacitorChargeHandler(stack, Machines.capacitorHV_storage)
		);

		PackerHandler.registerEnergy(
				stack -> capacitors[3].isItemEqual(stack),
				stack -> new CapacitorChargeHandler(stack, Integer.MAX_VALUE, true)
		);

		PackerHandler.registerEnergy(
				EnergyHelper::isFluxItem,
				stack -> new IEnergyStorage()
				{
					@Override
					public int receiveEnergy(int maxReceive, boolean simulate)
					{
						return EnergyHelper.insertFlux(stack, maxReceive, simulate);
					}

					@Override
					public int extractEnergy(int maxExtract, boolean simulate)
					{
						return EnergyHelper.extractFlux(stack, maxExtract, simulate);
					}

					@Override
					public int getEnergyStored()
					{
						return EnergyHelper.getEnergyStored(stack);
					}

					@Override
					public int getMaxEnergyStored()
					{
						return EnergyHelper.getMaxEnergyStored(stack);
					}

					@Override
					public boolean canExtract()
					{
						return true;
					}

					@Override
					public boolean canReceive()
					{
						return true;
					}
				}
		);
	}

	public static void addForeignOreDict()
	{
		//IE Circuit Board
		OreDictionary.registerOre("circuitBasic", new ItemStack(IEContent.itemMaterial, 1, 27));
		//IE Gun Parts
		OreDictionary.registerOre("gungripWood", new ItemStack(IEContent.itemMaterial, 1, 13));
		OreDictionary.registerOre("gunbarrelSteel", new ItemStack(IEContent.itemMaterial, 1, 14));
		OreDictionary.registerOre("gunpartRevolver", new ItemStack(IEContent.itemMaterial, 1, 15));
		OreDictionary.registerOre("gunpartHammer", new ItemStack(IEContent.itemMaterial, 1, 16));

		//Sand for excavator entries
		OreDictionary.registerOre("sandRed", new ItemStack(Blocks.SAND, 1, 1));
		OreDictionary.registerOre("sandstoneRed", Blocks.RED_SANDSTONE);

		//Meat for production
		OreDictionary.registerOre("listAllMeatRaw", Items.PORKCHOP);
		OreDictionary.registerOre("listAllMeatRaw", Items.BEEF);
		OreDictionary.registerOre("listAllMeatRaw", Items.FISH);
		OreDictionary.registerOre("listAllMeatRaw", Items.CHICKEN);
		OreDictionary.registerOre("listAllMeatRaw", Items.RABBIT);
		OreDictionary.registerOre("listAllMeatRaw", Items.MUTTON);

		OreDictionary.registerOre("logWood", new ItemStack(IIContent.blockRubberLog));
		OreDictionary.registerOre("woodRubber", new ItemStack(IIContent.blockRubberLog));
		OreDictionary.registerOre("treeLeaves", new ItemStack(IIContent.blockRubberLeaves));
		OreDictionary.registerOre("treeSapling", new ItemStack(IIContent.blockRubberSapling));

		OreDictionary.registerOre("tnt", new ItemStack(Blocks.TNT));
		OreDictionary.registerOre("materialTNT", new ItemStack(Blocks.TNT));

		OreDictionary.registerOre("leadedConcrete", new ItemStack(IEContent.blockStoneDecoration, 1, BlockTypes_StoneDecoration.CONCRETE_LEADED.getMeta()));
	}
}
