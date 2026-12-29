package pl.pabilo8.immersiveintelligence.client.gui.deco.component.storage;

import blusunrize.immersiveengineering.client.ClientUtils;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.lwjgl.opengl.GL11;
import pl.pabilo8.immersiveintelligence.client.gui.deco.component.DecoComponent;
import pl.pabilo8.immersiveintelligence.client.gui.deco.util.DecoTextures;
import pl.pabilo8.immersiveintelligence.client.util.IIDrawUtils;
import pl.pabilo8.immersiveintelligence.common.util.IIColor;
import pl.pabilo8.immersiveintelligence.common.util.ResLoc;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * A group of DecoBars that can be drawn together.
 * This class allows for the management of multiple DecoBar instances,
 */
public class DecoBarGroup extends DecoComponent<DecoBarGroup>
{
	private final List<DecoBar> bars = new ArrayList<>();
	private boolean hasSpacing, horizontal;
	protected ResLoc backgroundLocation, iconBackgroundLocation;

	public DecoBarGroup(int x, int y)
	{
		super(x, y);
		withBackgroundLocation(DecoTextures.COMPONENT_FRAME, DecoTextures.BAR_ICON_BACKGROUND);
	}

	public DecoBarGroup withBackgroundLocation(ResLoc backgroundLocation, ResLoc iconBackgroundLocation)
	{
		this.backgroundLocation = backgroundLocation;
		this.iconBackgroundLocation = iconBackgroundLocation;
		return this;
	}

	public DecoBarGroup withSpacing()
	{
		hasSpacing = true;
		return this;
	}

	public DecoBarGroup withHorizontalMode(boolean horizontal)
	{
		this.horizontal = horizontal;
		return this;
	}

	public DecoBarGroup withBar(Consumer<DecoBar> bar)
	{
		DecoBar newBar = new DecoBar(0, 0);
		bar.accept(newBar);
		bars.add(newBar);
		return this;
	}

	@Override
	protected boolean initialize()
	{
		if(bars.isEmpty())
			return false;

		int length = 0;
		for(DecoBar bar : bars)
			length = Math.max(length, horizontal?bar.width: bar.height);

		int offset = 0, firstInset = 0;
		for(DecoBar bar : bars)
		{
			bar.withHorizontalMode(horizontal).withBackgroundLocation(backgroundLocation, iconBackgroundLocation);
			int thickness = horizontal?bar.height: bar.width;
			int slot = hasSpacing?Math.max(18, thickness): thickness;
			//Centre each bar in its slot and keep the first bar at the group origin.
			int inset = (slot-thickness)/2;
			if(offset==0)
				firstInset = inset;
			int position = offset+inset-firstInset;
			if(horizontal)
			{
				bar.x = hasSpacing?x: x+length-bar.width;
				bar.y = y+position;
			}
			else
			{
				bar.x = x+position;
				bar.y = y;
			}
			offset += slot;
		}

		if(!hasSpacing)
			offset += 6;
		withSize(horizontal?length: offset, horizontal?offset: length);
		return true;
	}

	@Override
	protected void draw(int mouseX, int mouseY, float partialTicks)
	{
		//Bind the atlas texture for drawing
		bindAtlas();
		IIDrawUtils draw = IIDrawUtils.startTexturedColored();

		//Draw bar backgrounds
		for(DecoBar bar : bars)
			bar.drawBarBackground(draw);

		if(!hasSpacing)
		{
			TextureAtlasSprite iconBgSprite = ClientUtils.getSprite(iconBackgroundLocation);
			draw.drawConnectedTexColorRect(
					horizontal?x+width-18: x-3, horizontal?y-3: y-9,
					horizontal?18: width, horizontal?height: 18, IIColor.WHITE,
					32, 32, 4, 4,
					iconBgSprite.getMinU(), iconBgSprite.getMaxU(),
					iconBgSprite.getMinV(), iconBgSprite.getMaxV()
			);
		}
		for(DecoBar bar : bars)
			bar.drawIcon(draw, hasSpacing);

		draw.finish();

		//Disable textures for drawing the gradient bars
		GlStateManager.disableTexture2D();
		GlStateManager.disableAlpha();
		GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
		GlStateManager.shadeModel(GL11.GL_SMOOTH);

		//Draw gradient bars
		draw = IIDrawUtils.startColored();
		for(DecoBar bar : bars)
			bar.drawBarGradient(draw);
		draw.finish();


		//Re-enable textures
		GlStateManager.enableTexture2D();
		GlStateManager.shadeModel(GL11.GL_FLAT);
		GlStateManager.disableBlend();
		GlStateManager.enableAlpha();


	}

	@Override
	public List<String> getTooltip()
	{
		List<String> tooltip = super.getTooltip();
		for(DecoBar bar : bars)
			tooltip.addAll(bar.getTooltip());
		return tooltip;
	}

	@Override
	public void cleanup()
	{
		bars.forEach(DecoComponent::cleanup);
	}
}
