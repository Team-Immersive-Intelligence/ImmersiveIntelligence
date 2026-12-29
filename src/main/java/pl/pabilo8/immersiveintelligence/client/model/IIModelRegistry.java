package pl.pabilo8.immersiveintelligence.client.model;

import blusunrize.immersiveengineering.api.energy.wires.ImmersiveNetHandler.Connection;
import blusunrize.immersiveengineering.client.ClientUtils;
import blusunrize.immersiveengineering.client.ImmersiveModelRegistry;
import blusunrize.immersiveengineering.client.models.ModelItemDynamicOverride;
import blusunrize.immersiveengineering.common.items.ItemIEBase;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.block.model.ModelRotation;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.client.model.obj.OBJLoader;
import net.minecraftforge.client.model.obj.OBJModel;
import net.minecraftforge.client.model.obj.OBJModel.OBJState;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import pl.pabilo8.immersiveintelligence.ImmersiveIntelligence;
import pl.pabilo8.immersiveintelligence.client.model.item.ModelDualPerspective;
import pl.pabilo8.immersiveintelligence.client.render.IReloadableModelContainer;
import pl.pabilo8.immersiveintelligence.client.util.amt.parts.AMTChain;
import pl.pabilo8.immersiveintelligence.common.IILogger;
import pl.pabilo8.immersiveintelligence.common.block.rotary_device.tileentity.TileEntityMechanicalConnectable;
import pl.pabilo8.immersiveintelligence.common.util.IIReference;
import pl.pabilo8.immersiveintelligence.common.util.ResLoc;
import pl.pabilo8.immersiveintelligence.common.util.item.IIIItemTextureOverride;
import pl.pabilo8.immersiveintelligence.common.util.item.IIItemEnum;
import pl.pabilo8.immersiveintelligence.common.util.item.ItemIIBase;
import pl.pabilo8.immersiveintelligence.common.util.item.ItemIISubItemsBase;

import java.util.*;

/**
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 14.09.2019
 * The bestest of best!
 * Blu, please make variables public (and available to addon makers)
 */
@SideOnly(Side.CLIENT)
public class IIModelRegistry extends ImmersiveModelRegistry
{
	/**
	 * The name is a big simplification, a <b>quad</b> cannot be empty, that would be a <b>lack of a quad</b>.<br>
	 * Instead, it's a very small quad to be displayed after a series of coloured ones, which fixes the rendering
	 */
	public static BakedQuad QUAD_EMPTY;
	public static ResLoc QUAD_EMPTY_RESLOC = ResLoc.of(IIReference.RES_BLOCK_MODEL, "singlequad").withExtension(ResLoc.EXT_OBJ);
	/**
	 * Publicly accessible instance of this model registry
	 */
	public static IIModelRegistry INSTANCE = new IIModelRegistry();
	//Yes
	public final HashMap<ModelResourceLocation, ItemModelReplacement> itemModelReplacements = new HashMap<>();
	private final Map<ResourceLocation, IReloadableModelContainer<?>> reloadableModels = new HashMap<>();
	private final List<IReloadableModelContainer<?>> temporaryReloadableModels = new ArrayList<>();
	private final HashMap<Connection, AMTChain> motorBeltConnections = new HashMap<>();

	/**
	 * Loads the empty quad model, which is rendered last to fix display issues with recolored faces
	 */
	private static void loadEmptyQuadModel()
	{
		try
		{
			OBJModel model = (OBJModel)OBJLoader.INSTANCE.loadModel(QUAD_EMPTY_RESLOC).process(ImmutableMap.of("flip-v", String.valueOf(true)));
			BakedQuad[] quads = model
					.bake(new OBJState(ImmutableList.of("empty"), true, ModelRotation.X0_Y0), DefaultVertexFormats.BLOCK, ClientUtils::getSprite)
					.getQuads(null, null, 0L).toArray(new BakedQuad[0]);
			QUAD_EMPTY = quads[0];
		} catch(Exception e)
		{
			throw new RuntimeException(e);
		}
	}

	@Override
	@SubscribeEvent
	public void onModelBakeEvent(ModelBakeEvent event)
	{
		for(Map.Entry<ModelResourceLocation, ItemModelReplacement> entry : itemModelReplacements.entrySet())
		{
			IBakedModel object = event.getModelRegistry().getObject(entry.getKey());
			if(object!=null)
				try
				{
					event.getModelRegistry().putObject(entry.getKey(), entry.getValue().createBakedModel(object));
				} catch(Exception e)
				{
					IILogger.error("Could not bake model for "+object);
					IILogger.error(e);
				}
		}
		loadEmptyQuadModel();

	}

	/**
	 * General method for registering a custom item model, handles {@link ItemIISubItemsBase}, {@link ItemIIBase} and {@link ItemIEBase}
	 *
	 * @param item        item to be registered
	 * @param modID       Mod ID / domain used for model path
	 * @param replacement replacement item model
	 */
	public void registerCustomItemModel(Item item, String modID, ItemModelReplacement replacement)
	{
		if(item instanceof ItemIIBase)
			if(item instanceof ItemIISubItemsBase)
			{
				ItemIISubItemsBase<?> itemSub = (ItemIISubItemsBase<?>)item;
				for(IIItemEnum subItem : itemSub.getSubItems())
					itemModelReplacements.put(new ModelResourceLocation(
									new ResourceLocation(modID, itemSub.itemName+"/"+subItem.getName()), "inventory"),
							replacement);
			}
			else
				itemModelReplacements.put(new ModelResourceLocation(
								new ResourceLocation(modID, ((ItemIIBase)item).itemName), "inventory"),
						replacement);
		else if(item instanceof ItemIEBase)
		{
			ResourceLocation loc = new ResourceLocation(modID, ((ItemIEBase)item).itemName);
			itemModelReplacements.put(new ModelResourceLocation(loc, "inventory"), replacement);
		}
		else
		{
			//item.immersiveintelligence.name
			String[] split = item.getUnlocalizedName().split("\\.");
			if(split.length >= 3)
				itemModelReplacements.put(new ModelResourceLocation(new ResourceLocation(split[1], split[2]), "inventory"), replacement);
		}
	}

	@Override
	public void registerCustomItemModel(ItemStack stack, ItemModelReplacement replacement)
	{
		if(stack.getItem() instanceof ItemIIBase item)
			if(item instanceof ItemIISubItemsBase<?> itemSub)
				itemModelReplacements.put(new ModelResourceLocation(
						new ResourceLocation(ImmersiveIntelligence.MODID,
								itemSub.itemName+"/"+itemSub.stackToSub(stack).getName()), "inventory"), replacement);
			else
				itemModelReplacements.put(new ModelResourceLocation(new ResourceLocation(ImmersiveIntelligence.MODID, item.itemName), "inventory"), replacement);
		else
			super.registerCustomItemModel(stack, replacement);
	}

	/**
	 * Registers an item model that keeps the normal baked model for GUI/inventory rendering,
	 * while delegating all world and hand perspectives to a custom replacement model.
	 *
	 * @param item        item to be registered
	 * @param modID       Mod ID / domain used for model path
	 * @param replacement replacement item model used outside GUI rendering
	 */
	public void registerDualCustomItemModel(Item item, String modID, final ItemModelReplacement replacement)
	{
		registerCustomItemModel(item, modID, new ImmersiveModelRegistry.ItemModelReplacement()
		{
			@Override
			public IBakedModel createBakedModel(IBakedModel existingModel)
			{
				IBakedModel perspectiveModel = replacement.createBakedModel(existingModel);
				IBakedModel guiModel = item instanceof IIIItemTextureOverride?new ModelItemDynamicOverride(existingModel, null): existingModel;
				return new ModelDualPerspective(guiModel, perspectiveModel==null?guiModel: perspectiveModel);
			}
		});
	}

	/**
	 * Overloaded method of registering a dynamic override item model for an IE item, but only for specified meta values
	 *
	 * @param item  item to be registered
	 * @param modID Mod ID / domain used for model path
	 * @param IDs   item meta IDs for this registration
	 * @see #registerCustomItemModel(Item, String, ItemModelReplacement)
	 */
	public void registerCustomItemModel(ItemIEBase item, String modID, int... IDs)
	{
		for(int id : IDs)
			itemModelReplacements.put(new ModelResourceLocation(
							new ResourceLocation(modID, item.itemName+"/"+item.getSubNames()[id]), "inventory"),
					new ImmersiveModelRegistry.ItemModelReplacement()
					{
						@Override
						public IBakedModel createBakedModel(IBakedModel existingModel)
						{
							return new ModelItemDynamicOverride(existingModel, null);
						}
					});
	}

	/**
	 * Overloaded method of registering a dynamic override item model for an IE item using meta values
	 */
	public void registerCustomItemModel(ItemIIBase item)
	{
		registerCustomItemModel((Item)item);
	}

	public void registerCustomItemModel(Item item)
	{
		registerCustomItemModel(item, ImmersiveIntelligence.MODID, new ImmersiveModelRegistry.ItemModelReplacement()
		{
			@Override
			public IBakedModel createBakedModel(IBakedModel existingModel)
			{
				return new ModelItemDynamicOverride(existingModel, null);
			}
		});
	}

	public void addReloadableModel(IReloadableModelContainer<?> model, ResourceLocation modelName)
	{
		reloadableModels.put(modelName, model);
	}

	/**
	 * Adds a temporary model to the registry, which will be removed after registering sprites
	 *
	 * @param temp the model to be added
	 */
	public void addTemporaryModel(IReloadableModelContainer<?> temp)
	{
		temporaryReloadableModels.add(temp);
	}

	public void removeReloadableModel(IReloadableModelContainer<?> model)
	{
		reloadableModels.remove(model);
	}

	public void reloadRegisteredModels()
	{
		reloadableModels.values().forEach(IReloadableModelContainer::reloadModels);
	}

	public boolean reloadModel(ResourceLocation modelName)
	{
		reloadableModels.forEach((s, iReloadableModelContainer) ->
		{
			if(s.equals(modelName))
				iReloadableModelContainer.reloadModels();
		});
		return reloadableModels.keySet().stream().anyMatch(resourceLocation -> resourceLocation.equals(modelName));
	}

	public Set<ResourceLocation> getReloadableModels()
	{
		return reloadableModels.keySet();
	}

	public void registerSprites(TextureMap map)
	{
		//Removable temporary models
		temporaryReloadableModels.forEach(mod -> mod.registerSprites(map));
		temporaryReloadableModels.clear();
		//Actual models
		reloadableModels.values().forEach(mod -> mod.registerSprites(map));
	}

	/**
	 * Gets or creates a motor belt connection model for the given connection.
	 *
	 * @param te         the rotary connector at the start of the belt
	 * @param connection the connection to get the model for
	 * @return the motor belt connection model for the given connection, or a new one if it doesn't exist yet
	 */
	public AMTChain getMotorBeltConnectionModel(TileEntityMechanicalConnectable te, Connection connection)
	{
		return motorBeltConnections.computeIfAbsent(connection, c -> AMTChain.getChainForNetwork(te, connection));
	}

	/**
	 * Finds and removes a motor belt connection model
	 *
	 * @param connection the connection to remove the model for
	 */
	public void removeMotorBeltConnectionModel(Connection connection)
	{
		AMTChain remove = motorBeltConnections.remove(connection);
		/*if(remove!=null)
			remove.disposeOf();*/
	}
}
