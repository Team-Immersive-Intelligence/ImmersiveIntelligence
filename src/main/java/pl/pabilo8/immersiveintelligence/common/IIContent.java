package pl.pabilo8.immersiveintelligence.common;

import blusunrize.immersiveengineering.api.MultiblockHandler.IMultiblock;
import blusunrize.immersiveengineering.api.tool.ChemthrowerHandler.ChemthrowerEffect;
import blusunrize.immersiveengineering.api.tool.ChemthrowerHandler.ChemthrowerEffect_Potion;
import blusunrize.immersiveengineering.common.util.FakePlayerUtil;
import net.minecraft.block.Block;
import net.minecraft.block.IGrowable;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.HorseArmorType;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor.ArmorMaterial;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.RayTraceResult.Type;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.EnumHelper;
import net.minecraftforge.event.entity.player.BonemealEvent;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import pl.pabilo8.immersiveintelligence.ImmersiveIntelligence;
import pl.pabilo8.immersiveintelligence.api.ammo.parts.AmmoComponent;
import pl.pabilo8.immersiveintelligence.api.ammo.parts.AmmoCore;
import pl.pabilo8.immersiveintelligence.api.ammo.parts.AmmoPropellant;
import pl.pabilo8.immersiveintelligence.api.upgrade.Upgrade;
import pl.pabilo8.immersiveintelligence.api.upgrade.UpgradeUtils.UpgradePurpose;
import pl.pabilo8.immersiveintelligence.common.ammo.components.*;
import pl.pabilo8.immersiveintelligence.common.ammo.components.explosives.AmmoComponentHMX;
import pl.pabilo8.immersiveintelligence.common.ammo.components.explosives.AmmoComponentRDX;
import pl.pabilo8.immersiveintelligence.common.ammo.components.explosives.AmmoComponentTNT;
import pl.pabilo8.immersiveintelligence.common.ammo.components.incendiary.AmmoComponentWhitePhosphorus;
import pl.pabilo8.immersiveintelligence.common.ammo.components.nuke.AmmoComponentNuke;
import pl.pabilo8.immersiveintelligence.common.ammo.cores.*;
import pl.pabilo8.immersiveintelligence.common.ammo.propellants.*;
import pl.pabilo8.immersiveintelligence.common.block.data_device.BlockIIDataDevice;
import pl.pabilo8.immersiveintelligence.common.block.fortification.*;
import pl.pabilo8.immersiveintelligence.common.block.metal_device.BlockIIFluidPipe;
import pl.pabilo8.immersiveintelligence.common.block.metal_device.BlockIIMetalDecoration;
import pl.pabilo8.immersiveintelligence.common.block.metal_device.BlockIIMetalDevice;
import pl.pabilo8.immersiveintelligence.common.block.metal_device.BlockIIMetalDevice1;
import pl.pabilo8.immersiveintelligence.common.block.mines.BlockIIRadioExplosives;
import pl.pabilo8.immersiveintelligence.common.block.mines.BlockIITellermine;
import pl.pabilo8.immersiveintelligence.common.block.mines.BlockIITripmine;
import pl.pabilo8.immersiveintelligence.common.block.mines.BlockIITripwireConnector;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.gate_multiblock.BlockIIGateMultiblock;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock0.BlockIIMetalMultiblock0;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.BlockIIMetalMultiblock1;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.tileentity.emplacement.weapon.*;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.wooden_multiblock.BlockIIWoodenMultiblock;
import pl.pabilo8.immersiveintelligence.common.block.rotary_device.BlockIIGearbox;
import pl.pabilo8.immersiveintelligence.common.block.rotary_device.BlockIIMechanicalConnector;
import pl.pabilo8.immersiveintelligence.common.block.rotary_device.BlockIIMechanicalDevice;
import pl.pabilo8.immersiveintelligence.common.block.rotary_device.BlockIIMechanicalDevice1;
import pl.pabilo8.immersiveintelligence.common.block.simple.*;
import pl.pabilo8.immersiveintelligence.common.block.simple.BlockIICatwalkBase.CatwalkType;
import pl.pabilo8.immersiveintelligence.common.block.simple.BlockIIConcreteDecoration.ConcreteDecorations;
import pl.pabilo8.immersiveintelligence.common.block.simple.BlockIIMetalBase.Metals;
import pl.pabilo8.immersiveintelligence.common.block.simple.BlockIIPaintedTinSheetmetal.PaintedColors;
import pl.pabilo8.immersiveintelligence.common.item.*;
import pl.pabilo8.immersiveintelligence.common.item.ammo.ItemIIAmmoCasing;
import pl.pabilo8.immersiveintelligence.common.item.ammo.ItemIIAmmoRailgunGrenade;
import pl.pabilo8.immersiveintelligence.common.item.ammo.ItemIIBulletMagazine;
import pl.pabilo8.immersiveintelligence.common.item.ammo.ItemIINavalMine;
import pl.pabilo8.immersiveintelligence.common.item.ammo.artillery.ItemIIAmmoArtilleryHeavy;
import pl.pabilo8.immersiveintelligence.common.item.ammo.artillery.ItemIIAmmoArtilleryLight;
import pl.pabilo8.immersiveintelligence.common.item.ammo.artillery.ItemIIAmmoArtilleryMedium;
import pl.pabilo8.immersiveintelligence.common.item.ammo.artillery.ItemIIAmmoMortar;
import pl.pabilo8.immersiveintelligence.common.item.ammo.grenade.ItemIIAmmoGrenade;
import pl.pabilo8.immersiveintelligence.common.item.ammo.gun.*;
import pl.pabilo8.immersiveintelligence.common.item.ammo.missile.ItemIIAmmoGuidedMissile;
import pl.pabilo8.immersiveintelligence.common.item.ammo.missile.ItemIIAmmoRocketHeavy;
import pl.pabilo8.immersiveintelligence.common.item.ammo.missile.ItemIIAmmoRocketLight;
import pl.pabilo8.immersiveintelligence.common.item.armor.*;
import pl.pabilo8.immersiveintelligence.common.item.crafting.*;
import pl.pabilo8.immersiveintelligence.common.item.crafting.material.*;
import pl.pabilo8.immersiveintelligence.common.item.data.ItemIIDataWireCoil;
import pl.pabilo8.immersiveintelligence.common.item.data.ItemIIFunctionalCircuit;
import pl.pabilo8.immersiveintelligence.common.item.data.ItemIIPunchtape;
import pl.pabilo8.immersiveintelligence.common.item.data.ItemIISmallWireCoil;
import pl.pabilo8.immersiveintelligence.common.item.mechanical.ItemIIMotorBelt;
import pl.pabilo8.immersiveintelligence.common.item.mechanical.ItemIIMotorGear;
import pl.pabilo8.immersiveintelligence.common.item.tools.*;
import pl.pabilo8.immersiveintelligence.common.item.tools.backpack.*;
import pl.pabilo8.immersiveintelligence.common.item.weapons.*;
import pl.pabilo8.immersiveintelligence.common.util.IBatchOredictRegister;
import pl.pabilo8.immersiveintelligence.common.util.IIColor;
import pl.pabilo8.immersiveintelligence.common.util.advancements.UpgradeTrigger;
import pl.pabilo8.immersiveintelligence.common.util.block.BlockIIFluid;
import pl.pabilo8.immersiveintelligence.common.util.block.BlockIISlab;
import pl.pabilo8.immersiveintelligence.common.util.block.BlockIIStairs;
import pl.pabilo8.immersiveintelligence.common.world.BiomeWasteland;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import static pl.pabilo8.immersiveintelligence.ImmersiveIntelligence.MODID;
import static pl.pabilo8.immersiveintelligence.common.CommonProxy.makeFluid;

/**
 * @author Pabilo8 (pabilo@iiteam.net)
 * @ii-approved 0.3.1
 * @since 08.12.2020
 */
public class IIContent
{
	public static final List<Block> BLOCKS = new ArrayList<>();
	public static final List<Item> ITEMS = new ArrayList<>();
	public static final List<Class<? extends TileEntity>> TILE_ENTITIES = new ArrayList<>();
	public static final List<IMultiblock> MULTIBLOCKS = new ArrayList<>();

	public static final IICreativeTab II_CREATIVE_TAB = new IICreativeTab(MODID);
	public static final UpgradeTrigger UPGRADE_TRIGGER = UpgradeTrigger.INSTANCE;

	//--- Upgrades ---//
	//allows filling items with fluids
	public static final Upgrade UPGRADE_PACKER_FLUID = new Upgrade("packer_fluid")
			.withType(UpgradePurpose.FULL_CONVERSION);
	//allows charging items with IF
	public static final Upgrade UPGRADE_PACKER_ENERGY = new Upgrade("packer_energy")
			.withType(UpgradePurpose.FULL_CONVERSION);
	//allows (re)naming items on conveyor
	public static final Upgrade UPGRADE_PACKER_NAMING = new Upgrade("packer_naming")
			.withType(UpgradePurpose.SPECIAL);
	//makes packer accept minecarts instead of items
	public static final Upgrade UPGRADE_PACKER_RAILWAY = new Upgrade("packer_railway")
			.withType(UpgradePurpose.FULL_CONVERSION);

	//used by effect crates
	public static final Upgrade UPGRADE_INSERTER = new Upgrade("inserter")
			.withType(UpgradePurpose.SPECIAL);

	//increases machine speed
	public static final Upgrade UPGRADE_IMPROVED_GEARBOX = new Upgrade("improved_gearbox")
			.withType(UpgradePurpose.SPEED);
	//more sawdust for cost of planks
	public static final Upgrade UPGRADE_SAW_UNREGULATOR = new Upgrade("saw_unregulator")
			.withType(UpgradePurpose.EFFICIENCY);

	//allows printing punchtapes
	public static final Upgrade UPGRADE_PRESS_PUNCHTAPES = new Upgrade("printing_press/punchtapes")
			.withType(UpgradePurpose.SPECIAL);
	//allows printing bound pages, books and newspapers
	public static final Upgrade UPGRADE_PRESS_BATCHING = new Upgrade("printing_press/batching")
			.withType(UpgradePurpose.SPECIAL)
			.withWIPStatus();
	//allows printing envelopes
	public static final Upgrade UPGRADE_PRESS_ENVELOPER = new Upgrade("printing_press/enveloper")
			.withType(UpgradePurpose.SPECIAL)
			.withWIPStatus();

	//allows the radar to detect radio signal emitters and send their positions
	public static final Upgrade UPGRADE_RADIO_LOCATORS = new Upgrade("radio_locators");

	//Initialized by Weather2CompatHandler when Weather2 compatibility is enabled.
	public static Upgrade UPGRADE_WEATHER_ANOMALY_DETECTORS = null;

	//changes the projectile workshop to *fill* projectiles
	public static final Upgrade UPGRADE_CORE_FILLER = new Upgrade("core_filler")
			.withType(UpgradePurpose.FULL_CONVERSION);

	//adds razor wire on top of a gate
	public static final Upgrade UPGRADE_RAZOR_WIRE = new Upgrade("razor_wire")
			.withType(UpgradePurpose.DEFENSE_SYSTEM);
	//allows connecting redstone wire to a gate
	public static final Upgrade UPGRADE_REDSTONE_ACTIVATION = new Upgrade("rs_activation")
			.withType(UpgradePurpose.SPECIAL);

	//data input machine upgrade
	public static final Upgrade UPGRADE_ADVANCED_DATA = new Upgrade("advanced_data")
			.withType(UpgradePurpose.DATA);
	//arithemtic logic machine upgrade
	public static final Upgrade UPGRADE_MEMORY = new Upgrade("memory")
			.withType(UpgradePurpose.DATA);
	public static final Upgrade UPGRADE_CIRCUIT_RACKS = new Upgrade("circuit_racks")
			.withType(UpgradePurpose.CAPACITY);

	public static final Upgrade UPGRADE_EMPLACEMENT_WEAPON_MACHINEGUN =
			new UpgradeEmplacementWeapon<>("machinegun", EmplacementWeaponMachinegun::new);
	public static final Upgrade UPGRADE_EMPLACEMENT_WEAPON_IROBSERVER =
			new UpgradeEmplacementWeapon<>("infrared_observer", EmplacementWeaponInfraredObserver::new);
	public static final Upgrade UPGRADE_EMPLACEMENT_WEAPON_AUTOCANNON =
			new UpgradeEmplacementWeapon<>("autocannon", EmplacementWeaponAutocannon::new);
	public static final Upgrade UPGRADE_EMPLACEMENT_WEAPON_HEAVY_CHEMTHROWER =
			new UpgradeEmplacementWeapon<>("heavy_chemthrower", EmplacementWeaponHeavyChemthrower::new);
	public static final Upgrade UPGRADE_EMPLACEMENT_WEAPON_HEAVY_RAILGUN =
			new UpgradeEmplacementWeapon<>("heavy_railgun", EmplacementWeaponHeavyRailgun::new);
	public static final Upgrade UPGRADE_EMPLACEMENT_SEARCHLIGHT =
			new UpgradeEmplacementWeapon<>("searchlight", EmplacementWeaponSearchlight::new);
	public static final Upgrade UPGRADE_EMPLACEMENT_SPOTLIGHT_TOWER =
			new UpgradeEmplacementWeapon<>("spotlight_tower", EmplacementWeaponSpotlightTower::new);
	public static final Upgrade UPGRADE_EMPLACEMENT_WEAPON_TESLA =
			new UpgradeEmplacementWeapon<>("tesla", EmplacementWeaponTeslaCoil::new);
	public static final Upgrade UPGRADE_EMPLACEMENT_WEAPON_CPDS =
			new UpgradeEmplacementWeapon<>("cpds", EmplacementWeaponCPDS::new);
	public static final Upgrade UPGRADE_EMPLACEMENT_WEAPON_MORTAR =
			new UpgradeEmplacementWeapon<>("mortar", EmplacementWeaponMortar::new);
	public static final Upgrade UPGRADE_EMPLACEMENT_WEAPON_LIGHT_HOWITZER =
			new UpgradeEmplacementWeapon<>("light_howitzer", EmplacementWeaponLightHowitzer::new);
	public static final Upgrade UPGRADE_EMPLACEMENT_WEAPON_MLRS =
			new UpgradeEmplacementWeapon<>("rocket_launcher", EmplacementWeaponRocketLauncher::new);
	public static final Upgrade UPGRADE_EMPLACEMENT_WEAPON_GUIDED_MISSILE_LAUNCHER =
			new UpgradeEmplacementWeapon<>("guided_missile_launcher", EmplacementWeaponGuidedMissileLauncher::new);

	public static final Upgrade UPGRADE_SOVEREIGNTY = new Upgrade("sovereignty")
			.withType(UpgradePurpose.DEFENSE_SYSTEM)
			.withWIPStatus();

	public static final Upgrade UPGRADE_EMPLACEMENT_FALLBACK_GRENADES = new Upgrade("emplacement/emergency_smoke")
			.withType(UpgradePurpose.DEFENSE_SYSTEM);
	public static final Upgrade UPGRADE_EMPLACEMENT_STURDY_BEARINGS = new Upgrade("emplacement/sturdy_bearings")
			.withType(UpgradePurpose.EFFICIENCY);

	public static final Upgrade UPGRADE_EMPLACEMENT_MACHINEGUN_HEAVYBARREL = new Upgrade("emplacement/machinegun/heavy_barrel")
			.withType(UpgradePurpose.SPEED);
	public static final Upgrade UPGRADE_EMPLACEMENT_MACHINEGUN_WATERCOOLED = new Upgrade("emplacement/machinegun/watercooled")
			.withType(UpgradePurpose.EFFICIENCY);

	public static final Upgrade UPGRADE_FLAGPOLE_CAPTURE_DEFIANCE = new Upgrade("flagpole/capture_defiance")
			.withType(UpgradePurpose.DEFENSE_SYSTEM);
	public static final Upgrade UPGRADE_FLAGPOLE_TASER_LOCKS = new Upgrade("flagpole/taser_locks")
			.withType(UpgradePurpose.DEFENSE_SYSTEM)
			.withWIPStatus();
	public static final Upgrade UPGRADE_FLAGPOLE_DISTRESS_SIGNAL = new Upgrade("flagpole/distress_signal")
			.withType(UpgradePurpose.DEFENSE_SYSTEM)
			.withWIPStatus();
	public static final Upgrade UPGRADE_FLAGPOLE_UNIT_POST = new Upgrade("flagpole/unit_post")
			.withType(UpgradePurpose.FULL_CONVERSION)
			.withWIPStatus();

	public static final Upgrade UPGRADE_VEHICLE_SMALL_STORAGE = new Upgrade("vehicle/small/storage")
			.withType(UpgradePurpose.CAPACITY);
	public static final Upgrade UPGRADE_VEHICLE_SMALL_ADDITIONAL_TANK = new Upgrade("vehicle/small/fluid_tank")
			.withType(UpgradePurpose.CAPACITY);
	public static final Upgrade UPGRADE_VEHICLE_ADDITIONAL_PASSENGER_SEAT = new Upgrade("vehicle/small/passenger_seat")
			.withType(UpgradePurpose.CAPACITY);
	public static final Upgrade UPGRADE_VEHICLE_WOODGAS = new Upgrade("vehicle/woodgas")
			.withType(UpgradePurpose.SPECIAL);

	//--- Items ---//
	//materials
	public static final ItemIIMaterial itemMaterial = new ItemIIMaterial();
	public static final ItemIIMaterialIngot itemMaterialIngot = new ItemIIMaterialIngot();
	public static final ItemIIMaterialPlate itemMaterialPlate = new ItemIIMaterialPlate();
	public static final ItemIIMaterialRod itemMaterialRod = new ItemIIMaterialRod();
	public static final ItemIIMaterialDust itemMaterialDust = new ItemIIMaterialDust();
	public static final ItemIIMaterialNugget itemMaterialNugget = new ItemIIMaterialNugget();
	public static final ItemIIMaterialWire itemMaterialWire = new ItemIIMaterialWire();
	public static final ItemIIMaterialSpring itemMaterialSpring = new ItemIIMaterialSpring();
	public static final ItemIIMaterialGem itemMaterialGem = new ItemIIMaterialGem();
	public static final ItemIIMaterialBoule itemMaterialBoule = new ItemIIMaterialBoule();
	public static final ItemIIMaterialCatalyst itemMaterialCatalyst = new ItemIIMaterialCatalyst();
	public static final ItemIIMaterialDye itemMaterialDye = new ItemIIMaterialDye();
	public static final ItemIIMetalPressMold itemPressMold = new ItemIIMetalPressMold();
	public static final ItemIIVulcanizerMold itemVulcanizerMold = new ItemIIVulcanizerMold();
	public static final ItemIIFunctionalCircuit itemCircuit = new ItemIIFunctionalCircuit();
	public static final ItemIIMotorBelt itemMotorBelt = new ItemIIMotorBelt();
	public static final ItemIIMotorGear itemMotorGear = new ItemIIMotorGear();
	//ammo
	public static final ItemIIAmmoCasing itemAmmoCasing = new ItemIIAmmoCasing();
	public static final ItemIIAmmoArtilleryHeavy itemAmmoHeavyArtillery = new ItemIIAmmoArtilleryHeavy();
	public static final ItemIIAmmoArtilleryMedium itemAmmoMediumArtillery = new ItemIIAmmoArtilleryMedium();
	public static final ItemIIAmmoArtilleryLight itemAmmoLightArtillery = new ItemIIAmmoArtilleryLight();
	public static final ItemIIAmmoMortar itemAmmoMortar = new ItemIIAmmoMortar();
	public static final ItemIIAmmoGuidedMissile itemAmmoGuidedMissile = new ItemIIAmmoGuidedMissile();
	public static final ItemIIAmmoRocketHeavy itemAmmoRocketHeavy = new ItemIIAmmoRocketHeavy();
	public static final ItemIIAmmoRocketLight itemAmmoRocketLight = new ItemIIAmmoRocketLight();
	public static final ItemIIAmmoLightGun itemAmmoLightGun = new ItemIIAmmoLightGun();
	public static final ItemIIAmmoAutocannon itemAmmoAutocannon = new ItemIIAmmoAutocannon();
	public static final ItemIIAmmoRailgunGrenade itemRailgunGrenade = new ItemIIAmmoRailgunGrenade();
	public static final ItemIIAmmoGrenade itemGrenade = new ItemIIAmmoGrenade();
	public static final ItemIIAmmoMachinegun itemAmmoMachinegun = new ItemIIAmmoMachinegun();
	public static final ItemIIAmmoAssaultRifle itemAmmoAssaultRifle = new ItemIIAmmoAssaultRifle();
	public static final ItemIIAmmoSubmachinegun itemAmmoSubmachinegun = new ItemIIAmmoSubmachinegun();
	public static final ItemIIAmmoRevolver itemAmmoRevolver = new ItemIIAmmoRevolver();
	public static final ItemIIBulletMagazine itemBulletMagazine = new ItemIIBulletMagazine();
	public static final ItemIICasingPouch itemCasingPouch = new ItemIICasingPouch();
	//tools
	public static final ItemIISkycrateMount itemSkycrateMount = new ItemIISkycrateMount();
	public static final ItemIILighter itemLighter = new ItemIILighter();
	public static final ItemIIElectricHammer itemHammer = new ItemIIElectricHammer();
	public static final ItemIIElectricWrench itemElectricWrench = new ItemIIElectricWrench();
	public static final ItemIIElectricWirecutter itemWirecutter = new ItemIIElectricWirecutter();
	public static final ItemIIWrench itemWrench = new ItemIIWrench();
	public static final ItemIITrenchShovel itemTrenchShovel = new ItemIITrenchShovel();
	public static final ItemIITripodPeriscope itemTripodPeriscope = new ItemIITripodPeriscope();
	public static final ItemIIMineDetector itemMineDetector = new ItemIIMineDetector();
	public static final ItemIIDrillHead itemDrillhead = new ItemIIDrillHead();
	public static final ItemIITachometer itemTachometer = new ItemIITachometer();
	public static final ItemIIClipboard itemClipboard = new ItemIIClipboard();
	public static final ItemIIDataWireCoil itemDataWireCoil = new ItemIIDataWireCoil();
	public static final ItemIISmallWireCoil itemSmallWireCoil = new ItemIISmallWireCoil();
	public static final ItemIITripWireCoil itemTripWireCoil = new ItemIITripWireCoil();
	public static final ItemIIMinecart itemMinecart = new ItemIIMinecart();
	public static final ItemIIRadioTuner itemRadioTuner = new ItemIIRadioTuner();
	public static final ItemIIMeasuringCup itemMeasuringCup = new ItemIIMeasuringCup();
	public static final ItemIIPrecisionTool itemPrecisionTool = new ItemIIPrecisionTool();
	public static final ItemIIAssemblyScheme itemAssemblyScheme = new ItemIIAssemblyScheme();
	public static final ItemIISawBlade itemSawblade = new ItemIISawBlade();
	public static final ItemIIBinoculars itemBinoculars = new ItemIIBinoculars();
	public static final ItemIIMachinegun itemMachinegun = new ItemIIMachinegun();
	public static final ItemIISubmachinegun itemSubmachinegun = new ItemIISubmachinegun();
	public static final ItemIIAssaultRifle itemAssaultRifle = new ItemIIAssaultRifle();
	public static final ItemIIRifle itemRifle = new ItemIIRifle();
	public static final ItemIIMortar itemMortar = new ItemIIMortar();
	public static final ItemIIWeaponUpgrade itemWeaponUpgrade = new ItemIIWeaponUpgrade();

	//Armor
	public static final ArmorMaterial ARMOR_MATERIAL_LIGHT_ENGINEER = EnumHelper.addArmorMaterial("light_engineer_armor",
			ImmersiveIntelligence.MODID+":light_engineer_armor", 42,
			new int[]{4, 7, 8, 4}, 0, SoundEvents.ITEM_ARMOR_EQUIP_IRON, 2);
	public static final ItemIILightEngineerHelmet itemLightEngineerHelmet = new ItemIILightEngineerHelmet();
	public static final ItemIILightEngineerChestplate itemLightEngineerChestplate = new ItemIILightEngineerChestplate();
	public static final ItemIILightEngineerLeggings itemLightEngineerLeggings = new ItemIILightEngineerLeggings();
	public static final ItemIILightEngineerBoots itemLightEngineerBoots = new ItemIILightEngineerBoots();
	public static final ItemIIArmorUpgrade itemArmorUpgrade = new ItemIIArmorUpgrade();

	//Horse Armor
	public static final ItemIIHorseArmor itemBrassHorseArmor = new ItemIIHorseArmor("brass_horse_armor",
			EnumHelper.addEnum(HorseArmorType.class, "II_BRASS", new Class<?>[]{String.class, int.class},
					MODID+":textures/entity/horse/armor/horse_armor_brass.png", 5)
	);
	public static final ItemIIHorseArmor itemSteelHorseArmor = new ItemIIHorseArmor("steel_horse_armor",
			EnumHelper.addEnum(HorseArmorType.class, "II_STEEL", new Class<?>[]{String.class, int.class},
					MODID+":textures/entity/horse/armor/horse_armor_steel.png", 9)
	);
	//Backpacks
	public static final ItemIIAdvancedPowerPack itemAdvancedPowerPack = new ItemIIAdvancedPowerPack();
	public static final ItemIIBackPack itemBackpack = new ItemIIBackPack();
	public static final ItemIIFluidPack itemFluidPack = new ItemIIFluidPack();
	public static final ItemIIParachutePack itemParachutePack = new ItemIIParachutePack();
	public static final ItemIIRadioPack itemRadioPack = new ItemIIRadioPack();
	public static final String NBT_AdvancedPowerpack = "II:Powerpack";
	//Data
	@IBatchOredictRegister(oreDict = "punchtape")
	public static final ItemIIPunchtape itemPunchtape = new ItemIIPunchtape();
	public static final ItemIIPrintedPage itemPrintedPage = new ItemIIPrintedPage();
	public static final ItemIILogisticTag itemLogisticTag = new ItemIILogisticTag();
	public static final ItemIITracerPowder itemTracerPowder = new ItemIITracerPowder();
	//Icon Placeholder Item
	public static final ItemIIPlaceholderIcon itemPlaceholderIcon = new ItemIIPlaceholderIcon();
	//rubber
	public static final BlockIIRubberLog blockRubberLog = new BlockIIRubberLog();

	//--- Blocks ---//
	public static final BlockIIRubberLeaves blockRubberLeaves = new BlockIIRubberLeaves();
	public static final BlockIIRubberSapling blockRubberSapling = new BlockIIRubberSapling();
	public static final BlockIICharredLog blockCharredLog = new BlockIICharredLog();
	public static final BlockIIScorched blockScorched = new BlockIIScorched();
	public static final BlockIIScorchedPanel blockScorchedPanel = new BlockIIScorchedPanel();
	public static final BlockIIScorchedSlab blockScorchedSlab = new BlockIIScorchedSlab();
	public static final BlockIIChemicalIngredient blockChemicalIngredient = new BlockIIChemicalIngredient();
	//metal
	@IBatchOredictRegister(oreDict = "ore")
	public static final BlockIIOre blockOre = new BlockIIOre();
	@IBatchOredictRegister(oreDict = "sheetmetal")
	public static final BlockIIMetalBase blockSheetmetal = new BlockIIMetalBase("sheetmetal");
	@IBatchOredictRegister(oreDict = "block")
	public static final BlockIIMetalBase blockMetalStorage = new BlockIIMetalBase("storage");
	@IBatchOredictRegister(oreDict = "slab")
	public static final BlockIISlab<Metals> blockMetalSlabs = new BlockIISlab<>(blockSheetmetal);
	@IBatchOredictRegister(oreDict = "slabSheetmetal")
	public static final BlockIISlab<Metals> blockSheetmetalSlabs = new BlockIISlab<>(blockMetalStorage);
	//painted tin sheetmetal
	public static final BlockIIPaintedTinSheetmetal blockPaintedTinSheetmetal = new BlockIIPaintedTinSheetmetal();
	@IBatchOredictRegister(oreDict = "slabPaintedSheetmetalTin")
	public static final BlockIISlab<PaintedColors> blockPaintedTinSheetmetalSlabs = new BlockIISlab<>(blockPaintedTinSheetmetal);
	//regular blocks
	public static final BlockIISandbags blockSandbags = new BlockIISandbags();
	public static final BlockIIClothDecoration blockClothDecoration = new BlockIIClothDecoration();
	public static final BlockIIMetalDecoration blockMetalDecoration = new BlockIIMetalDecoration();
	//catwalks
	public static final BlockIICatwalk<CatwalkType> blockCatwalk = new BlockIICatwalk<>(CatwalkType.class, Material.IRON);
	public static final BlockIICatwalkStairs<CatwalkType> blockCatwalkStairs = new BlockIICatwalkStairs<>(CatwalkType.class, Material.IRON);
	//harbor decorations
	public static final BlockIIHarbor blockHarbor = new BlockIIHarbor();
	public static final BlockIIHarborSupport blockHarborSupport = new BlockIIHarborSupport();
	//b e t o n
	public static final BlockIIConcreteDecoration blockConcreteDecoration = new BlockIIConcreteDecoration();
	public static final BlockIISlab<ConcreteDecorations> blockConcreteSlabs = new BlockIISlab<>(blockConcreteDecoration);
	public static final BlockIIStairs[] blockIIConcreteStairs = BlockIIConcreteDecoration.getStairs();
	//mesh fences
	public static final BlockIIMetalChainFence blockMetalFortification = new BlockIIMetalChainFence();
	public static final BlockIIWoodenChainFence blockWoodenFortification = new BlockIIWoodenChainFence();
	//tank trap
	public static final BlockIIMetalFortification1 blockMetalFortification1 = new BlockIIMetalFortification1();
	//devices
	public static final BlockIIMetalDevice blockMetalDevice = new BlockIIMetalDevice();
	public static final BlockIIMetalDevice1 blockMetalDevice1 = new BlockIIMetalDevice1();
	public static final BlockIIFluidPipe blockFluidPipe = new BlockIIFluidPipe();
	public static final BlockIIDataDevice blockDataConnector = new BlockIIDataDevice();
	public static final BlockIISmallCrate blockSmallCrate = new BlockIISmallCrate();
	public static final BlockIIClipboard blockClipboard = new BlockIIClipboard();
	public static final BlockIIBackpack blockBackpack = new BlockIIBackpack();
	//explosives
	public static final BlockIIAdvancedExplosives blockAdvancedExplosives = new BlockIIAdvancedExplosives();
	//ammunition
	public static final BlockIIMineSign blockMineSign = new BlockIIMineSign();
	public static final BlockIITripmine blockTripmine = new BlockIITripmine();
	public static final BlockIITellermine blockTellermine = new BlockIITellermine();
	public static final BlockIIRadioExplosives blockRadioExplosives = new BlockIIRadioExplosives();
	public static final ItemIINavalMine itemNavalMine = new ItemIINavalMine();
	public static final BlockIITripwireConnector blockTripwireConnector = new BlockIITripwireConnector();
	//rotary devices
	public static final BlockIIMechanicalDevice blockMechanicalDevice = new BlockIIMechanicalDevice();
	public static final BlockIIMechanicalDevice1 blockMechanicalDevice1 = new BlockIIMechanicalDevice1();
	public static final BlockIIGearbox blockGearbox = new BlockIIGearbox();
	public static final BlockIIMechanicalConnector blockMechanicalConnector = new BlockIIMechanicalConnector();
	public static final BlockIIWoodenMultiblock blockWoodenMultiblock = new BlockIIWoodenMultiblock();
	//multiblocks
	public static final BlockIIMetalMultiblock0 blockMetalMultiblock0 = new BlockIIMetalMultiblock0();
	public static final BlockIIMetalMultiblock1 blockMetalMultiblock1 = new BlockIIMetalMultiblock1();
	public static final BlockIIGateMultiblock blockFenceGateMultiblock = new BlockIIGateMultiblock();
	//--- Ammunition System ---//
	//ammo cores
	public static final AmmoCore ammoCoreCopper = new AmmoCoreCopper();
	public static final AmmoCore ammoCoreBrass = new AmmoCoreBrass();
	public static final AmmoCore ammoCoreLead = new AmmoCoreLead();
	public static final AmmoCore ammoCoreIron = new AmmoCoreIron();
	public static final AmmoCore ammoCoreSteel = new AmmoCoreSteel();
	public static final AmmoCore ammoCoreTungsten = new AmmoCoreTungsten();
	public static final AmmoCore ammoCoreUranium = new AmmoCoreUranium();
	public static final AmmoCore ammoCorePabilium = new AmmoCorePabilium();
	public static final AmmoCore ammoCoreRubber = new AmmoCoreRubber();
	//ammo components
	public static final AmmoComponent ammoComponentTNT = new AmmoComponentTNT();
	public static final AmmoComponent ammoComponentRDX = new AmmoComponentRDX();
	public static final AmmoComponent ammoComponentHMX = new AmmoComponentHMX();
	public static final AmmoComponent ammoComponentNuke = new AmmoComponentNuke();
	public static final AmmoComponent ammoComponentWhitePhosphorus = new AmmoComponentWhitePhosphorus();
	public static final AmmoComponent ammoComponentFirework = new AmmoComponentFirework();
	public static final AmmoComponent ammoComponentTracerPowder = new AmmoComponentTracerPowder();
	public static final AmmoComponent ammoComponentFlarePowder = new AmmoComponentFlarePowder();
	public static final AmmoComponent ammoComponentPropaganda = new AmmoComponentPropaganda();
	public static final AmmoComponent ammoComponentTesla = new AmmoComponentTesla();
	public static final AmmoComponent ammoComponentFish = new AmmoComponentFish();
	//ammo propellants
	public static final AmmoPropellant ammoPropellantGunpowder = new AmmoPropellantGunpowder();
	public static final AmmoPropellant ammoPropellantCordite = new AmmoPropellantCordite();
	public static final AmmoPropellant ammoPropellantHMX = new AmmoPropellantHMX();
	public static final AmmoPropellant ammoPropellantRDX = new AmmoPropellantRDX();
	public static final AmmoPropellant ammoPropellantRocketFuel = new AmmoPropellantRocketFuel();
	public static final AmmoPropellant ammoPropellantExperimentalRocketFuel = new AmmoPropellantRocketFuelExperimental();
	public static final AmmoPropellant ammoPropellantStableRocketFuel = new AmmoPropellantRocketFuelStable();
	//Shares code with Immersive Energy, long live II-IEn Cooperation!
	public static List<Predicate<TileEntity>> tileEntitiesWeDontLike = new ArrayList<>();
	//fluid blocks
	public static BlockIIFluid blockFluidInkBlack, blockFluidInkCyan, blockFluidInkMagenta, blockFluidInkYellow;
	public static BlockIIFluid blockFluidEtchingAcid, blockFluidSulfuricAcid, blockFluidNitricAcid, blockFluidHydrofluoricAcid, blockFluidHydrochloricAcid, blockFluidAquaRegia, blockFluidChloroplatinicAcid, blockFluidFormicAcid;
	public static BlockIIFluid blockFluidAmmonia, blockFluidMethanol;
	public static BlockIIFluid blockFluidRocketPropellant;
	public static BlockIIFluid blockFluidBrine;
	public static BlockIIFluid blockFluidFertilizer, blockFluidHerbicide, blockFluidDecontaminant, blockFluidPurifyingAgent;
	public static BlockIIFluid blockGasHydrogen, blockGasOxygen, blockGasChlorine, blockGasCO2, blockGasCO;
	public static BlockIIFluid blockGasNitrousOxide, blockGasNitrogenDioxide;
	public static BlockIIFluid blockGasMustardGas;
	public static BlockIIFluid blockFluidLatex;
	public static BlockIIFluid blockFluidPanzerConcrete, blockFluidUberConcrete;
	public static BlockIIFluid blockAcetaldol, blockAtropine, blockGlycerin, blockAceticAcid, blockHydrazine, blockMonomethylHydrazine, blockNitroglycerin, blockHydrogenPeroxide, blockNitrogenTetroxide, blockSodiumHypochlorite;
	public static BlockIIFluid blockButadiene, blockSulfurDioxide, blockSulfurTrioxide, blockHydrogenSulfide, blockArgon, blockNitrogen, blockTearGas, blockPhosgene, blockSarin, blockTabun;
	//fluids
	public static Fluid fluidInkBlack, fluidInkCyan, fluidInkMagenta, fluidInkYellow;
	public static Fluid fluidEtchingAcid, fluidSulfuricAcid, fluidHydrofluoricAcid, fluidHydrochloricAcid, fluidAquaRegia, fluidChloroplatinicAcid, fluidNitricAcid, fluidFormicAcid;
	public static Fluid fluidAmmonia, fluidMethanol;
	public static Fluid fluidRocketPropellant;
	public static Fluid fluidBrine;
	public static Fluid fluidChromiumIron, fluidChromiumIronCharged;
	public static Fluid fluidIronChloride, fluidIronChlorideCharged;
	public static Fluid fluidLeadAcid, fluidLeadAcidCharged;
	public static Fluid fluidZincChloride, fluidZincChlorideCharged;
	public static Fluid fluidFertilizer, fluidHerbicide, fluidDecontaminant, fluidPurifyingAgent;
	public static Fluid gasHydrogen, gasOxygen, gasChlorine, gasCO2, gasCO;
	public static Fluid gasNitrousOxide, gasNitrogenDioxide;
	public static Fluid gasMustardGas;
	public static Fluid fluidLatex, fluidMilk;
	public static Fluid fluidPanzerConcrete, fluidUberConcrete;
	public static Fluid fluidAcetaldol, fluidAtropine, fluidGlycerin, fluidAceticAcid, fluidHydrazine, fluidMonomethylHydrazine, fluidNitroglycerin, fluidHydrogenPeroxide, fluidNitrogenTetroxide, fluidSodiumHypochlorite;
	public static Fluid gasButadiene, gasSulfurDioxide, gasSulfurTrioxide, gasHydrogenSulfide, gasArgon, gasNitrogen, gasTearGas, gasPhosgene, gasSarin, gastabun;
	//biomes
	public static BiomeWasteland biomeWasteland = new BiomeWasteland();

	static
	{
		IIContent.fluidInkBlack = makeFluid("ink", IIColor.fromHex("282828"), false, 6000, 2250);
		IIContent.fluidInkCyan = makeFluid("ink_cyan", IIColor.fromHex("468884"), false, 6000, 2250);
		IIContent.fluidInkMagenta = makeFluid("ink_magenta", IIColor.fromHex("6e375e"), false, 6000, 2250);
		IIContent.fluidInkYellow = makeFluid("ink_yellow", IIColor.fromHex("777033"), false, 6000, 2250);
		IIContent.fluidEtchingAcid = makeFluid("etching_acid", IIColor.fromHex("dd938a29"), false, 2900, 1200);
		IIContent.fluidSulfuricAcid = makeFluid("sulfuric_acid", IIColor.fromHex("dd48410f"), false, 1830, 2670);
		IIContent.fluidHydrofluoricAcid = makeFluid("hydrofluoric_acid", IIColor.fromHex("dd142929"), false, 1170, 981);
		IIContent.fluidHydrochloricAcid = makeFluid("hydrochloric_acid", IIColor.fromHex("d5ddc8"), false, 1190, 1400);
		IIContent.fluidAquaRegia = makeFluid("aqua_regia", IIColor.fromHex("c7a95c"), false, 1410, 1800);
		IIContent.fluidChloroplatinicAcid = makeFluid("chloroplatinic_acid", IIColor.fromHex("d9a441"), false, 1450, 1800);
		IIContent.fluidFormicAcid = makeFluid("formic_acid", IIColor.fromHex("a3b1b1"), false, 1221, 1784);
		IIContent.fluidNitricAcid = makeFluid("nitric_acid", IIColor.fromHex("cbcbc2"), false, 1510, 2500);
		IIContent.fluidBrine = makeFluid("brine", IIColor.fromHex("757cbd"), false, 1030, 1002);
		IIContent.fluidChromiumIron = makeFluid("ii_chromium_iron_electrolyte", IIColor.fromHex("60604a"), false, 1200, 1200);
		IIContent.fluidChromiumIronCharged = makeFluid("ii_charged_chromium_iron_electrolyte", IIColor.fromHex("ac672a"), false, 1200, 1200);
		IIContent.fluidIronChloride = makeFluid("ii_iron_chloride_electrolyte", IIColor.fromHex("748d61"), false, 1200, 1200);
		IIContent.fluidIronChlorideCharged = makeFluid("ii_charged_iron_chloride_electrolyte", IIColor.fromHex("db9325"), false, 1200, 1200);
		IIContent.fluidLeadAcid = makeFluid("ii_lead_acid_electrolyte", IIColor.fromHex("71777e"), false, 1200, 1200);
		IIContent.fluidLeadAcidCharged = makeFluid("ii_charged_lead_acid_electrolyte", IIColor.fromHex("ab97cf"), false, 1200, 1200);
		IIContent.fluidZincChloride = makeFluid("ii_zinc_chloride_electrolyte", IIColor.fromHex("768f99"), false, 1200, 1200);
		IIContent.fluidZincChlorideCharged = makeFluid("ii_charged_zinc_chloride_electrolyte", IIColor.fromHex("66caca"), false, 1200, 1200);
		IIContent.fluidFertilizer = makeFluid("fertilizer", IIColor.fromHex("dd4d2c23"), false, 1000, 1000);
		IIContent.fluidHerbicide = makeFluid("herbicide", IIColor.fromHex("dd6d5c41"), false, 1000, 1000);
		IIContent.fluidDecontaminant = makeFluid("decontaminant", IIColor.fromHex("dd546f4d"), false, 1000, 1000);
		IIContent.gasHydrogen = makeFluid("hydrogen", IIColor.fromHex("97e2fc"), true, -1000+100, 88);
		IIContent.gasOxygen = makeFluid("oxygen", IIColor.fromHex("97e2fc"), true, -1000+200, 204);
		IIContent.gasNitrousOxide = makeFluid("nitrous_oxide", IIColor.fromHex("e6e6e6"), true, -1000+100, 88);
		IIContent.gasNitrogenDioxide = makeFluid("nitrogen_dioxide", IIColor.fromHex("a65a35"), true, -1000+100, 88);
		IIContent.gasCO2 = makeFluid("carbon_dioxide", IIColor.fromHex("22000000"), true, -1000+100, 147);
		IIContent.gasCO = makeFluid("carbon_monoxide", IIColor.fromHex("55000000"), true, -1000+145, 166);
//		IIContent.fluidHexamine = makeFluid("hexamine", IIColor.fromHex("788d8d"), true, -1000+100, 132);
		IIContent.gasChlorine = makeFluid("chlorine", IIColor.fromHex("cdfaaf"), true, -1000+100, 132);
		IIContent.fluidAmmonia = makeFluid("ammonia", IIColor.fromHex("f0e5d1"), false, 771, 1007);
		IIContent.fluidMethanol = makeFluid("methanol", IIColor.fromHex("806d94"), false, 792, 553);
		IIContent.fluidRocketPropellant = makeFluid("rocket_propellant", IIColor.fromHex("c98461"), false, 860, 1450);
		IIContent.fluidLatex = makeFluid("latex", IIColor.fromHex("cccccc"), false, 4300, 3500);
		IIContent.fluidPanzerConcrete = makeFluid("liquid_panzerconcrete", IIColor.fromHex("777777"), false, 2400, 3000);
		IIContent.fluidUberConcrete = makeFluid("liquid_uberconcrete", IIColor.fromHex("555555"), false, 3000, 3500);
		IIContent.gasMustardGas = makeFluid("mustard_gas", IIColor.fromHex("e6e6e6"), true, 127, 340);
		IIContent.gasPhosgene = makeFluid("phosgene", IIColor.fromHex("e6e6e6"), true, -200+100, 120);
		IIContent.gastabun = makeFluid("tabun", IIColor.fromHex("e6e6e6"), false, 250, 140);
		IIContent.gasSarin = makeFluid("sarin", IIColor.fromHex("e6e6e6"), true, 320, 80);
		IIContent.fluidMilk = makeFluid("milk", "item.milk.name", IIColor.fromHex("ffffff"), false, 1000, 1200, 0, 298);

		IIContent.fluidAcetaldol = makeFluid("acetaldol", IIColor.fromHex("fffabf"), false, 1000, 1200);
		IIContent.fluidAtropine = makeFluid("atropine", IIColor.fromHex("ad7d7"), false, 1000, 1200);
		IIContent.fluidGlycerin = makeFluid("glycerin", IIColor.fromHex("e6e3e3"), false, 1000, 1200);
		IIContent.fluidAceticAcid = makeFluid("acetic_acid", IIColor.fromHex("f2f0f0"), false, 1000, 1200);
		IIContent.fluidHydrazine = makeFluid("hydrazine", IIColor.fromHex("ff7373"), false, 1000, 1200);
		IIContent.fluidMonomethylHydrazine = makeFluid("monomethylhydrazine", IIColor.fromHex("c68d68"), false, 1000, 1200);
		IIContent.fluidNitroglycerin = makeFluid("nitroglycerin", IIColor.fromHex("97c7fc"), false, 1000, 1200);
		IIContent.fluidHydrogenPeroxide = makeFluid("hydrogen_peroxide", IIColor.fromHex("97c7fc"), false, 1000, 1200);
		IIContent.fluidNitrogenTetroxide = makeFluid("nitrogen_tetroxide", IIColor.fromHex("d68b4a"), false, 1000, 1200);
		IIContent.fluidSodiumHypochlorite = makeFluid("sodium_hypochlorite", IIColor.fromHex("97c7fc"), false, 1000, 1200);

		IIContent.gasButadiene = makeFluid("butadiene", IIColor.fromHex("f0f2d0"), true, -1000+100, 88);
		IIContent.gasSulfurDioxide = makeFluid("sulfur_dioxide", IIColor.fromHex("e6faaf"), true, -1000+100, 88);
		IIContent.gasSulfurTrioxide = makeFluid("sulfur_trioxide", IIColor.fromHex("e6faaf"), true, -1000+100, 88);
		IIContent.gasHydrogenSulfide = makeFluid("hydrogen_sulfide", IIColor.fromHex("e6e6e6"), true, -1000+100, 88);
		IIContent.gasArgon = makeFluid("argon", IIColor.fromHex("e6e6e6"), true, -1000+100, 88);
		IIContent.gasNitrogen = makeFluid("nitrogen", IIColor.fromHex("e6e6e6"), true, -1000+100, 88);
		IIContent.gasTearGas = makeFluid("tear_gas", IIColor.fromHex("fffffc"), true, -500+100, 240);

		IIContent.blockFluidInkBlack = new BlockIIFluid("ink", IIContent.fluidInkBlack, Material.WATER);
		IIContent.blockFluidInkCyan = new BlockIIFluid("ink_cyan", IIContent.fluidInkCyan, Material.WATER);
		IIContent.blockFluidInkMagenta = new BlockIIFluid("ink_magenta", IIContent.fluidInkMagenta, Material.WATER);
		IIContent.blockFluidInkYellow = new BlockIIFluid("ink_yellow", IIContent.fluidInkYellow, Material.WATER);
		IIContent.blockFluidEtchingAcid = new BlockIIFluid("etching_acid", IIContent.fluidEtchingAcid, Material.WATER);
		IIContent.blockFluidSulfuricAcid = new BlockIIFluid("sulfuric_acid", IIContent.fluidSulfuricAcid, Material.WATER);
		IIContent.blockFluidNitricAcid = new BlockIIFluid("nitric_acid", IIContent.fluidNitricAcid, Material.WATER);
		IIContent.blockFluidHydrofluoricAcid = new BlockIIFluid("hydrofluoric_acid", IIContent.fluidHydrofluoricAcid, Material.WATER);
		IIContent.blockFluidHydrochloricAcid = new BlockIIFluid("hydrochloric_acid", IIContent.fluidHydrochloricAcid, Material.WATER)
				.setPotionEffects(new PotionEffect(IIPotions.corrosion, 40, 1));
		IIContent.blockFluidAquaRegia = new BlockIIFluid("aqua_regia", IIContent.fluidAquaRegia, Material.WATER)
				.setPotionEffects(new PotionEffect(IIPotions.corrosion, 40, 1));
		IIContent.blockFluidChloroplatinicAcid = new BlockIIFluid("chloroplatinic_acid", IIContent.fluidChloroplatinicAcid, Material.WATER)
				.setPotionEffects(new PotionEffect(IIPotions.corrosion, 40, 1));
		IIContent.blockFluidFormicAcid = new BlockIIFluid("formic_acid", IIContent.fluidFormicAcid, Material.WATER);
		IIContent.blockFluidBrine = new BlockIIFluid("brine", IIContent.fluidBrine, Material.WATER);
		IIContent.blockFluidFertilizer = new BlockIIFluid("fertilizer", IIContent.fluidFertilizer, Material.WATER);
		IIContent.blockFluidFertilizer.setChemthrowerEffect(new ChemthrowerEffect()
		{
			@Override
			public void applyToEntity(EntityLivingBase target, @Nullable EntityPlayer shooter, ItemStack thrower, Fluid fluid)
			{

			}

			@Override
			public void applyToBlock(World world, RayTraceResult mop, @Nullable EntityPlayer shooter, ItemStack thrower, Fluid fluid)
			{
				BlockPos pos = mop.getBlockPos();
				if(shooter==null)
					shooter = FakePlayerUtil.getFakePlayer(world);
				if(shooter!=null)
				{
					//Usually contacts with farmland, meaning the crop is a block up
					if(!(world.getBlockState(pos).getBlock() instanceof IGrowable))
						pos = pos.up();

					//Simulate bonemeal action (perhaps some mods handle it differently)
					IBlockState state = world.getBlockState(pos);
					MinecraftForge.EVENT_BUS.post(new BonemealEvent(shooter, world, pos, state,
							EnumHand.MAIN_HAND, new ItemStack(Items.DYE, 64)));

					//Grow
					if(state.getBlock() instanceof IGrowable growable)
						if(growable.canGrow(world, pos, state, world.isRemote))
							if(!world.isRemote)
								if(growable.canUseBonemeal(world, world.rand, pos, state))
									growable.grow(world, world.rand, pos, state);
				}
			}
		});
		IIContent.blockFluidHerbicide = new BlockIIFluid("herbicide", IIContent.fluidHerbicide, Material.WATER);
		IIContent.blockFluidHerbicide.setPotionEffects(new PotionEffect(MobEffects.POISON, 60, 1));
		IIContent.blockFluidHerbicide.setChemthrowerEffect(effects -> new ChemthrowerEffect_Potion(null, 0, effects)
		{
			@Override
			public void applyToBlock(World world, RayTraceResult mop, @Nullable EntityPlayer shooter, ItemStack thrower, Fluid fluid)
			{
				if(mop.typeOfHit==Type.BLOCK)
				{
					BlockPos pos = mop.getBlockPos();
					if(!(world.getBlockState(pos).getBlock() instanceof IGrowable))
						pos = pos.up();

					IBlockState state = world.getBlockState(pos);
					while(state.getBlock() instanceof IGrowable)
					{
						if(!state.getBlock().isFullCube(state))
							world.setBlockToAir(pos);
						else
							world.setBlockState(pos, Blocks.DIRT.getDefaultState());

						pos = pos.up();
						state = world.getBlockState(pos);
					}
				}
			}
		});
		IIContent.blockFluidDecontaminant = new BlockIIFluid("decontaminant", IIContent.fluidDecontaminant, Material.WATER);
		IIContent.blockFluidLatex = new BlockIIFluid("latex", IIContent.fluidLatex, Material.WATER);
		IIContent.blockFluidPanzerConcrete = new BlockIIFluid("liquid_panzerconcrete", IIContent.fluidPanzerConcrete, Material.WATER);
		IIContent.blockFluidUberConcrete = new BlockIIFluid("liquid_uberconcrete", IIContent.fluidUberConcrete, Material.WATER);

		IIContent.blockFluidAmmonia = new BlockIIFluid("ammonia", IIContent.fluidAmmonia, Material.WATER);
		IIContent.blockFluidMethanol = new BlockIIFluid("methanol", IIContent.fluidMethanol, Material.WATER);
		IIContent.blockFluidRocketPropellant = new BlockIIFluid("rocket_propellant", IIContent.fluidRocketPropellant, Material.WATER);

		IIContent.blockAcetaldol = new BlockIIFluid("acetaldol", IIContent.fluidAcetaldol, Material.WATER);
		IIContent.blockAtropine = new BlockIIFluid("atropine", IIContent.fluidAtropine, Material.WATER);
		IIContent.blockGlycerin = new BlockIIFluid("glycerin", IIContent.fluidGlycerin, Material.WATER);
		IIContent.blockAceticAcid = new BlockIIFluid("acetic_acid", IIContent.fluidAceticAcid, Material.WATER);
		IIContent.blockHydrazine = new BlockIIFluid("hydrazine", IIContent.fluidHydrazine, Material.WATER);
		IIContent.blockMonomethylHydrazine = new BlockIIFluid("monomethylhydrazine", IIContent.fluidMonomethylHydrazine, Material.WATER);
		IIContent.blockNitroglycerin = new BlockIIFluid("nitroglycerin", IIContent.fluidNitroglycerin, Material.WATER);
		IIContent.blockHydrogenPeroxide = new BlockIIFluid("hydrogen_peroxide", IIContent.fluidHydrogenPeroxide, Material.WATER);
		IIContent.blockNitrogenTetroxide = new BlockIIFluid("nitrogen_tetroxide", IIContent.fluidNitrogenTetroxide, Material.WATER);
		IIContent.blockSodiumHypochlorite = new BlockIIFluid("sodium_hypochlorite", IIContent.fluidSodiumHypochlorite, Material.WATER);

		IIContent.blockGasHydrogen = new BlockIIFluid("hydrogen", IIContent.gasHydrogen, Material.WATER)
				.setPotionEffects(new PotionEffect(IIPotions.suffocator, 60, 1));
		IIContent.blockGasOxygen = new BlockIIFluid("oxygen", IIContent.gasOxygen, Material.WATER)
				.setPotionEffects(new PotionEffect(MobEffects.WATER_BREATHING, 20, 0), new PotionEffect(MobEffects.WEAKNESS, 60, 0), new PotionEffect(IIPotions.corrosion, 60, 0));
		IIContent.blockGasNitrousOxide = new BlockIIFluid("nitrous_oxide", IIContent.gasNitrousOxide, Material.WATER);
		IIContent.blockGasNitrogenDioxide = new BlockIIFluid("nitrogen_dioxide", IIContent.gasNitrogenDioxide, Material.WATER);
		IIContent.blockGasChlorine = new BlockIIFluid("chlorine", IIContent.gasChlorine, Material.WATER)
				.setPotionEffects(new PotionEffect(IIPotions.suffocator, 60, 1), new PotionEffect(MobEffects.BLINDNESS, 60, 0));
		IIContent.blockGasCO2 = new BlockIIFluid("carbon_dioxide", IIContent.gasCO2, Material.WATER)
				.setPotionEffects(new PotionEffect(IIPotions.suffocator, 60, 1), new PotionEffect(MobEffects.BLINDNESS, 60, 0));
		IIContent.blockGasCO = new BlockIIFluid("carbon_oxide", IIContent.gasCO, Material.WATER)
				.setPotionEffects(new PotionEffect(IIPotions.suffocator, 60, 1), new PotionEffect(MobEffects.BLINDNESS, 60, 0));
		IIContent.blockGasMustardGas = new BlockIIFluid("mustard_gas", IIContent.gasMustardGas, Material.WATER)
				.setPotionEffects(new PotionEffect(IIPotions.suffocator, 60, 1), new PotionEffect(MobEffects.POISON, 60, 0), new PotionEffect(IIPotions.poisonirritant, 60, 2));
		IIContent.blockHydrogenSulfide = new BlockIIFluid("hydrogen_sulfide", IIContent.gasHydrogenSulfide, Material.WATER)
				.setPotionEffects(new PotionEffect(IIPotions.suffocator, 60, 1), new PotionEffect(IIPotions.corrosion, 60, 0))
				.setFlammability(20, 5);
		IIContent.blockTearGas = new BlockIIFluid("tear_gas", IIContent.gasTearGas, Material.WATER)
				.setPotionEffects(new PotionEffect(IIPotions.suffocator, 60, 1), new PotionEffect(IIPotions.poisonirritant, 40, 0), new PotionEffect(MobEffects.BLINDNESS, 40, 0));
		IIContent.blockPhosgene = new BlockIIFluid("phosgene_gas", IIContent.gasPhosgene, Material.WATER)
				.setPotionEffects(new PotionEffect(IIPotions.suffocator, 60, 1), new PotionEffect(IIPotions.suffocatordelayed1, 60, 0), new PotionEffect(IIPotions.poisonirritant, 120, 0));
		IIContent.blockTabun = new BlockIIFluid("tabun", IIContent.gastabun, Material.WATER)
				.setPotionEffects(new PotionEffect(IIPotions.suffocator, 60, 1), new PotionEffect(IIPotions.neuroparalitic, 480, 0), new PotionEffect(MobEffects.HUNGER, 360, 4));
		IIContent.blockSarin = new BlockIIFluid("sarin_gas", IIContent.gasSarin, Material.WATER)
				.setPotionEffects(new PotionEffect(IIPotions.suffocator, 60, 1), new PotionEffect(MobEffects.NAUSEA, 120, 0), new PotionEffect(IIPotions.neuroparalitic, 240, 2));
	}

	//dummy method, called so that the static fields above get loaded
	public static void init()
	{
		new ItemStack(IIContent.itemLightEngineerHelmet);
	}

	public static void refreshFluidReferences()
	{
		IIContent.fluidInkBlack = FluidRegistry.getFluid("ink");
		IIContent.fluidInkCyan = FluidRegistry.getFluid("ink_cyan");
		IIContent.fluidInkMagenta = FluidRegistry.getFluid("ink_magenta");
		IIContent.fluidInkYellow = FluidRegistry.getFluid("ink_yellow");
		IIContent.fluidEtchingAcid = FluidRegistry.getFluid("etching_acid");
		IIContent.fluidSulfuricAcid = FluidRegistry.getFluid("sulfuric_acid");
		IIContent.fluidHydrofluoricAcid = FluidRegistry.getFluid("hydrofluoric_acid");
		IIContent.fluidHydrochloricAcid = FluidRegistry.getFluid("hydrochloric_acid");
		IIContent.fluidAquaRegia = FluidRegistry.getFluid("aqua_regia");
		IIContent.fluidChloroplatinicAcid = FluidRegistry.getFluid("chloroplatinic_acid");
		IIContent.fluidFormicAcid = FluidRegistry.getFluid("formic_acid");
		IIContent.fluidNitricAcid = FluidRegistry.getFluid("nitric_acid");
		IIContent.fluidBrine = FluidRegistry.getFluid("brine");
		IIContent.fluidChromiumIron = FluidRegistry.getFluid("ii_chromium_iron_electrolyte");
		IIContent.fluidChromiumIronCharged = FluidRegistry.getFluid("ii_charged_chromium_iron_electrolyte");
		IIContent.fluidIronChloride = FluidRegistry.getFluid("ii_iron_chloride_electrolyte");
		IIContent.fluidIronChlorideCharged = FluidRegistry.getFluid("ii_charged_iron_chloride_electrolyte");
		IIContent.fluidLeadAcid = FluidRegistry.getFluid("ii_lead_acid_electrolyte");
		IIContent.fluidLeadAcidCharged = FluidRegistry.getFluid("ii_charged_lead_acid_electrolyte");
		IIContent.fluidZincChloride = FluidRegistry.getFluid("ii_zinc_chloride_electrolyte");
		IIContent.fluidZincChlorideCharged = FluidRegistry.getFluid("ii_charged_zinc_chloride_electrolyte");
		IIContent.fluidFertilizer = FluidRegistry.getFluid("fertilizer");
		IIContent.fluidHerbicide = FluidRegistry.getFluid("herbicide");
		IIContent.fluidDecontaminant = FluidRegistry.getFluid("decontaminant");
		if(IIContent.fluidPurifyingAgent!=null)
			IIContent.fluidPurifyingAgent = FluidRegistry.getFluid("purifying_agent");
		IIContent.gasHydrogen = FluidRegistry.getFluid("hydrogen");
		IIContent.gasOxygen = FluidRegistry.getFluid("oxygen");
		IIContent.gasNitrousOxide = FluidRegistry.getFluid("nitrous_oxide");
		IIContent.gasNitrogenDioxide = FluidRegistry.getFluid("nitrogen_dioxide");
		IIContent.gasCO2 = FluidRegistry.getFluid("carbon_dioxide");
		IIContent.gasCO = FluidRegistry.getFluid("carbon_monoxide");
		IIContent.gasChlorine = FluidRegistry.getFluid("chlorine");
		IIContent.fluidAmmonia = FluidRegistry.getFluid("ammonia");
		IIContent.fluidMethanol = FluidRegistry.getFluid("methanol");
		IIContent.fluidRocketPropellant = FluidRegistry.getFluid("rocket_propellant");
		IIContent.fluidLatex = FluidRegistry.getFluid("latex");
		IIContent.fluidPanzerConcrete = FluidRegistry.getFluid("liquid_panzerconcrete");
		IIContent.fluidUberConcrete = FluidRegistry.getFluid("liquid_uberconcrete");
		IIContent.gasMustardGas = FluidRegistry.getFluid("mustard_gas");
		IIContent.gasPhosgene = FluidRegistry.getFluid("phosgene");
		IIContent.gasSarin = FluidRegistry.getFluid("sarin");
		IIContent.gastabun = FluidRegistry.getFluid("tabun");
		IIContent.fluidMilk = FluidRegistry.getFluid("milk");
		IIContent.fluidAcetaldol = FluidRegistry.getFluid("acetaldol");
		IIContent.fluidAtropine = FluidRegistry.getFluid("atropine");
		IIContent.fluidGlycerin = FluidRegistry.getFluid("glycerin");
		IIContent.fluidAceticAcid = FluidRegistry.getFluid("acetic_acid");
		IIContent.fluidHydrazine = FluidRegistry.getFluid("hydrazine");
		IIContent.fluidMonomethylHydrazine = FluidRegistry.getFluid("monomethylhydrazine");
		IIContent.fluidNitroglycerin = FluidRegistry.getFluid("nitroglycerin");
		IIContent.fluidHydrogenPeroxide = FluidRegistry.getFluid("hydrogen_peroxide");
		IIContent.fluidNitrogenTetroxide = FluidRegistry.getFluid("nitrogen_tetroxide");
		IIContent.fluidSodiumHypochlorite = FluidRegistry.getFluid("sodium_hypochlorite");
		IIContent.gasButadiene = FluidRegistry.getFluid("butadiene");
		IIContent.gasSulfurDioxide = FluidRegistry.getFluid("sulfur_dioxide");
		IIContent.gasSulfurTrioxide = FluidRegistry.getFluid("sulfur_trioxide");
		IIContent.gasHydrogenSulfide = FluidRegistry.getFluid("hydrogen_sulfide");
		IIContent.gasArgon = FluidRegistry.getFluid("argon");
		IIContent.gasNitrogen = FluidRegistry.getFluid("nitrogen");
		IIContent.gasTearGas = FluidRegistry.getFluid("tear_gas");
	}
}
