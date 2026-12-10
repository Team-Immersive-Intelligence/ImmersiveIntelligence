package pl.pabilo8.immersiveintelligence.client.render.mechanical_device;

import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import pl.pabilo8.immersiveintelligence.api.rotary.IIRotaryUtils;
import pl.pabilo8.immersiveintelligence.api.rotary.belt.MotorBeltType;
import pl.pabilo8.immersiveintelligence.client.render.IReloadableModelContainer;
import pl.pabilo8.immersiveintelligence.client.util.amt.AMTLoader;
import pl.pabilo8.immersiveintelligence.client.util.amt.models.AMTModel;
import pl.pabilo8.immersiveintelligence.client.util.amt.parts.AMT;
import pl.pabilo8.immersiveintelligence.client.util.amt.parts.AMTQuads;
import pl.pabilo8.immersiveintelligence.common.IILogger;

import java.util.HashMap;

public class BeltModelStorage implements IReloadableModelContainer<BeltModelStorage>
{
	private static final HashMap<MotorBeltType, AMTQuads> beltModels = new HashMap<>();

	//--- Belt Models ---//

	public static AMTQuads getModelForBelt(MotorBeltType belt)
	{
		return beltModels.get(belt);
	}

	//--- Model Loading ---//

	@Override
	public void registerSprites(TextureMap map)
	{
		IIRotaryUtils.getAllMotorBelts().forEach(m ->
				AMTLoader.preloadTexturesFromOBJ(m.getModelPath(), map));
	}

	@Override
	public void reloadModels()
	{
		beltModels.values().forEach(AMT::disposeOf);
		beltModels.clear();

		//Bake belt segments
		for(MotorBeltType value : IIRotaryUtils.getAllMotorBelts())
			try
			{
				beltModels.put(value, (AMTQuads)new AMTModel(DefaultVertexFormats.BLOCK, value.getModelPath()).batch("belt"));
			} catch(ArrayIndexOutOfBoundsException e)
			{
				IILogger.error("No AMT found for motor belt \""+value.getUniqueName()+"\". Is the model missing?");
			}
	}
}
