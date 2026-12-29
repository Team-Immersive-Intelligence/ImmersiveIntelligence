package pl.pabilo8.immersiveintelligence.common.util.item;

import blusunrize.immersiveengineering.api.crafting.IngredientStack;
import blusunrize.immersiveengineering.common.items.IEItemInterfaces.IColouredItem;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import pl.pabilo8.immersiveintelligence.ImmersiveIntelligence;
import pl.pabilo8.immersiveintelligence.client.IIClientUtils;
import pl.pabilo8.immersiveintelligence.common.IIContent;
import pl.pabilo8.immersiveintelligence.common.IIUtils;
import pl.pabilo8.immersiveintelligence.common.util.IIReference;
import pl.pabilo8.immersiveintelligence.common.util.item.IIItemEnum.IIItemProperties;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Use this class on items without sub-items (meta)
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 07.05.2019
 */
public class ItemIIBase extends Item implements IColouredItem
{
	public final String itemName;

	public ItemIIBase(String name, int stackSize)
	{
		this.setUnlocalizedName(ImmersiveIntelligence.MODID+"."+name);
		this.setCreativeTab(IIContent.II_CREATIVE_TAB);
		//set common parameters
		this.setHasSubtypes(false);
		this.setMaxStackSize(stackSize);
		this.itemName = name;

		//add item to list
		IIContent.ITEMS.add(this);
	}

	@SideOnly(Side.CLIENT)
	@Nullable
	@Override
	public FontRenderer getFontRenderer(@Nonnull ItemStack stack)
	{
		return IIClientUtils.fontRegular;
	}

	public IIItemProperties getItemProperties()
	{
		return IIUtils.getAnnotation(IIItemProperties.class, this);
	}

	//--- Crafting Utilities ---//

	public ItemStack getStack(int amount)
	{
		return new ItemStack(this, amount);
	}

	public IngredientStack getIngredientStack(int amount)
	{
		return new IngredientStack(getStack(amount));
	}

	@SideOnly(Side.CLIENT)
	@Nonnull
	public ModelResourceLocation getItemModel(@Nullable IIItemEnum subItem)
	{
		return new ModelResourceLocation(IIReference.RES_II.with(this.itemName), "inventory");
	}
}
