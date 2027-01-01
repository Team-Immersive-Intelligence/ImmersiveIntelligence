package pl.pabilo8.immersiveintelligence.client.render.item;

import blusunrize.immersiveengineering.common.util.ItemNBTHelper;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Items;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumHandSide;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.client.model.obj.OBJModel;
import pl.pabilo8.immersiveintelligence.client.util.amt.AMTUtils;
import pl.pabilo8.immersiveintelligence.client.util.amt.models.AMTModel;
import pl.pabilo8.immersiveintelligence.client.util.amt.parts.AMTBanner;
import pl.pabilo8.immersiveintelligence.client.util.amt.renderer.IBipedModifyingRenderer;
import pl.pabilo8.immersiveintelligence.client.util.amt.renderer.IIItemRendererAMT;
import pl.pabilo8.immersiveintelligence.client.util.amt.renderer.IIItemRendererAMT.RegisteredItemRenderer;
import pl.pabilo8.immersiveintelligence.common.IIContent;
import pl.pabilo8.immersiveintelligence.common.item.tools.ItemIIBattleStandard;
import pl.pabilo8.immersiveintelligence.common.util.IIReference;
import pl.pabilo8.immersiveintelligence.common.util.ResLoc;
import pl.pabilo8.immersiveintelligence.common.util.amt.AMTModelHeader;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.DiplomacyHandler;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.OwnerIdentity;

/**
 * @author Pabilo8 (pabilo@iiteam.net)
 * @ii-approved 0.3.2
 * @since 01.01.2027
 */
@RegisteredItemRenderer(name = "item/tools/battle_standard")
public class BattleStandardRenderer extends IIItemRendererAMT<ItemIIBattleStandard> implements IBipedModifyingRenderer
{
	private final ItemStack defaultBanner = new ItemStack(Items.BANNER, 1, EnumDyeColor.WHITE.getDyeDamage());
	private AMTModel model;
	private AMTBanner banner;

	public BattleStandardRenderer()
	{
		super(IIContent.itemBattleStandard, IIReference.RES_ITEM_MODEL.with("tools/battle_standard").withExtension(ResLoc.EXT_OBJ));
	}

	@Override
	public void draw(ItemStack stack, TransformType transform, BufferBuilder buf, Tessellator tes, float partialTicks)
	{
		String faction = ItemNBTHelper.getString(stack, ItemIIBattleStandard.FACTION_TAG);
		DiplomacyHandler diplomacy = DiplomacyHandler.getInstance(true);
		OwnerIdentity owner = faction.isEmpty()||!diplomacy.diplomacyInitialized?null: diplomacy.getIdentityByUUID(faction);
		ItemStack design = owner==null||owner.isInvalid()?ItemStack.EMPTY: owner.getBanner();
		this.banner.setBanner(design.isEmpty()?defaultBanner: design).setProperty(AMTUtils.getDebugProgress(120, partialTicks));
		this.model.render(tes, buf);
	}

	@Override
	public void compileModels(OBJModel model, AMTModelHeader header)
	{
		this.model = new AMTModel(DefaultVertexFormats.ITEM, model, header, AMTModelHeader::createParts);
		this.banner = ((AMTBanner)this.model.getPartRecursive("banner"));
		assert banner!=null;
		this.banner.setScale(new Vec3d(0.85, 0.85, 0.85));
	}

	@Override
	protected void nullifyModels()
	{
		AMTUtils.disposeOf(this.model);
	}

	@Override
	public boolean onBipedRender(EntityLivingBase livingBase, ModelBiped biped, ItemStack stack, EnumHand hand, float swingProgress, float partialTicks)
	{
		if((hand==EnumHand.MAIN_HAND)==(livingBase.getPrimaryHand()==EnumHandSide.RIGHT))
		{
			//Right hand
			biped.bipedRightArm.rotateAngleX = -1.25f;
			biped.bipedRightArm.rotateAngleY = -0.3125f;
			biped.bipedLeftArm.rotateAngleX = -1.25f;
			biped.bipedLeftArm.rotateAngleY = 0.75f;
			biped.bipedLeftArm.rotationPointZ = -1.5f;
		}
		else
		{
			//Left hand
			biped.bipedLeftArm.rotateAngleY = 0.3125f;
			biped.bipedLeftArm.rotateAngleX = -1.25f;
			biped.bipedRightArm.rotateAngleX = -1.25f;
			biped.bipedRightArm.rotateAngleY = -0.75f;
			biped.bipedRightArm.rotationPointZ = -1.5f;
		}

		return false;
	}
}
