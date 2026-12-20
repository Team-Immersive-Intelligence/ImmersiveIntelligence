package pl.pabilo8.immersiveintelligence.client.gui.deco.component.storage;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import pl.pabilo8.immersiveintelligence.client.IIClientUtils;
import pl.pabilo8.immersiveintelligence.client.gui.deco.component.DecoComponent;
import pl.pabilo8.immersiveintelligence.client.gui.deco.util.DecoTextures;
import pl.pabilo8.immersiveintelligence.client.util.IIDrawUtils;
import pl.pabilo8.immersiveintelligence.common.util.IIColor;
import pl.pabilo8.immersiveintelligence.common.util.IIReference;

import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * Displays a value clockwise around a square frame, starting at the top centre.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 17.12.2026
 */
public class DecoProgressRing extends DecoComponent<DecoProgressRing>
{
	private static final ResourceLocation DEFAULT_TEXTURE = IIReference.RES_TEXTURES_MANUAL.with("manual_lookup.png");
	private ResourceLocation texture = DEFAULT_TEXTURE;
	private IIColor color = IIReference.COLOR_IMMERSIVE_ORANGE, background = IIColor.fromHex("171717");
	private int minimum;
	private IntSupplier maximum = () -> 100;
	private Supplier<Integer> value = () -> 0;

	public DecoProgressRing(int x, int y)
	{
		super(x, y);
		withSize(22, 22);
	}

	public DecoProgressRing withLimits(int min, int max, Supplier<Integer> current)
	{
		minimum = min;
		maximum = () -> max;
		return withValueSupplier(current);
	}

	public DecoProgressRing withScaleMaximum(IntSupplier maximum)
	{
		this.maximum = maximum;
		return this;
	}

	public DecoProgressRing withValueSupplier(Supplier<Integer> current)
	{
		value = current;
		return this;
	}

	/**
	 * Uses the top left 22 by 22 pixels of a 32 by 32 texture.
	 */
	public DecoProgressRing withTexture(ResourceLocation texture)
	{
		this.texture = texture;
		return this;
	}

	public DecoProgressRing withColor(IIColor color)
	{
		this.color = color;
		return this;
	}

	public DecoProgressRing withBackgroundColor(IIColor background)
	{
		this.background = background;
		return this;
	}

	public float getProgress()
	{
		double range = maximum.getAsInt()-(double)minimum;
		return range <= 0?0: (float)MathHelper.clamp((value.get()-(double)minimum)/range, 0, 1);
	}

	@Override
	protected boolean initialize()
	{
		return true;
	}

	@Override
	protected void draw(int mouseX, int mouseY, float partialTicks)
	{
		GlStateManager.pushMatrix();
		GlStateManager.translate(x, y, 0);
		IIClientUtils.bindAtlas();
		IIDrawUtils.startTexturedColored()
				.drawConnectedTexColorRect(-2, -2, 22+6, 22+6, IIColor.WHITE, DecoTextures.SLOT_IE, 32, 32, 8, 8)
//				.drawConnectedTexColorRect(2, 2, 20, 20, IIColor.WHITE, DecoTextures.FRAME_IRON, 32, 32, 8, 8)
				.finish();
		GlStateManager.scale(width/22f, height/22f, 1);
		drawRing(getProgress(), texture, color, background);
		GlStateManager.popMatrix();
	}

	public static void drawRing(float progress)
	{
		drawRing(progress, DEFAULT_TEXTURE, IIReference.COLOR_IMMERSIVE_ORANGE, IIColor.MC_DARK_GRAY);
	}

	private static void drawRing(float progress, ResourceLocation texture, IIColor color, IIColor background)
	{
		IIClientUtils.bindTexture(texture);
		float length = progress*80;
		float topRight = MathHelper.clamp(length, 0, 11);
		float right = MathHelper.clamp(length-11, 0, 20);
		float bottom = MathHelper.clamp(length-31, 0, 20);
		float left = MathHelper.clamp(length-51, 0, 20);
		float topLeft = MathHelper.clamp(length-71, 0, 9);
		IIDrawUtils.startTexturedColored()
				//Background
				.drawTexColorRect(0, 0, 22, 22, background, 0, .6875f, 0, .6875f)
				//Top-Right
				.drawTexColorRect(11, 0, topRight, 2, color, .34375f, (11+topRight)/32, 0, .0625f)
				//Right
				.drawTexColorRect(20, 2, 2, right, color, .625f, .6875f, .0625f, (2+right)/32)
				//Bottom
				.drawTexColorRect(20-bottom, 20, bottom, 2, color, (20-bottom)/32, .625f, .625f, .6875f)
				//Left
				.drawTexColorRect(0, 20-left, 2, left, color, 0, .0625f, (20-left)/32, .625f)
				//Top-Left
				.drawTexColorRect(2, 0, topLeft, 2, color, .0625f, (2+topLeft)/32, 0, .0625f)
				.finish();
	}

	@Override
	public void cleanup()
	{
	}
}
