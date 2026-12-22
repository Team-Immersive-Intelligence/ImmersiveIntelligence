package pl.pabilo8.immersiveintelligence.common.item.crafting.material;

import pl.pabilo8.immersiveintelligence.common.item.crafting.material.ItemIIMaterialDust.MaterialsDust;
import pl.pabilo8.immersiveintelligence.common.util.IBatchOredictRegister;
import pl.pabilo8.immersiveintelligence.common.util.item.IICategory;
import pl.pabilo8.immersiveintelligence.common.util.item.IIItemEnum;
import pl.pabilo8.immersiveintelligence.common.util.item.IIItemEnum.IIItemProperties;
import pl.pabilo8.immersiveintelligence.common.util.item.ItemIISubItemsBase;
import pl.pabilo8.modworks.annotations.item.GeneratedItemModels;
import pl.pabilo8.modworks.annotations.item.GeneratedSubItemModel;

/**
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 11.05.2019
 */
@IBatchOredictRegister(oreDict = "dust")
@IIItemProperties(category = IICategory.RESOURCES)
public class ItemIIMaterialDust extends ItemIISubItemsBase<MaterialsDust>
{
	public ItemIIMaterialDust()
	{
		super("material_dust", 64, MaterialsDust.values());
	}

	@GeneratedItemModels(itemName = "material_dust", texturePath = "material/dust")
	public enum MaterialsDust implements IIItemEnum
	{
		TIN,
		BRASS,
		PLATINUM,
		TUNGSTEN,
		ZINC,
		SILICON,
		FLUORITE,
		QUARTZ,
		QUARTZ_DIRTY,
		PHOSPHORUS,
		DURALUMINIUM,
		STAINLESS_STEEL,
		CHROMIUM,
		SLAG,
		@GeneratedSubItemModel(customTexturePath = "immersiveengineering:items/material_dust_sulfur")
		ARSENIC
	}
}
