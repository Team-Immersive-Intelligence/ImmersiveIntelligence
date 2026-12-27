package pl.pabilo8.immersiveintelligence.client.gui.deco.component.storage;

import blusunrize.immersiveengineering.client.ClientUtils;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.TextFormatting;
import org.apache.commons.lang3.tuple.Pair;
import org.lwjgl.opengl.GL11;
import pl.pabilo8.immersiveintelligence.client.gui.deco.component.DecoComponent;
import pl.pabilo8.immersiveintelligence.client.gui.deco.util.DecoColors;
import pl.pabilo8.immersiveintelligence.client.gui.deco.util.DecoTextures;
import pl.pabilo8.immersiveintelligence.client.util.IIDrawUtils;
import pl.pabilo8.immersiveintelligence.common.util.IIColor;
import pl.pabilo8.immersiveintelligence.common.util.IIReference;
import pl.pabilo8.immersiveintelligence.common.util.ResLoc;

import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * Draws a value bar with an optional icon. Used for drawing stored energy bars.
 * Some methods are package-protected, so they can be used by DecoBarGroup.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @updated 08.12.2026
 * @since 16.07.2021
 */
@ParametersAreNonnullByDefault
public class DecoBar extends DecoComponent<DecoBar>
{
	protected ResLoc backgroundLocation, iconBackgroundLocation;
	@Nullable
	protected ResLoc iconLocation;
	private IIColor colorTop, colorBottom;
	private int minValue = 0, interpolatedValue = 0, maxValue = 2;
	private final List<Pair<IntSupplier, IIColor>> markedLevels = new ArrayList<>();
	private IntSupplier scaleMaximum;
	private Supplier<Integer> valueSupplier = () -> 1;
	private boolean smoothAnimation = false;
	/**
	 * If true, bar fills left->right. If false, fills bottom->top.
	 */
	private boolean horizontalMode = false;
	/**
	 * If true, do not auto-detect mode from dimensions.
	 */
	private boolean horizontalModeExplicit = false;
	/**
	 * If true, the bar icon is placed on bottom for vertical or on left side for horizontal bars
	 */
	private boolean swapIconDirection = false;

	public DecoBar(int x, int y)
	{
		super(x, y);
		withSize(12, 64+7);
		withColors(IIColor.BLACK, IIColor.WHITE);
		withBackgroundLocation(DecoTextures.COMPONENT_FRAME, DecoTextures.BAR_ICON_BACKGROUND);
	}

	@Deprecated
	public DecoBar(int x, int y, int w, int h, IIColor colorTop, IIColor colorBottom)
	{
		this(x, y);
		withSize(w, h);
		withColors(colorTop, colorBottom);
	}

	//--- Setters ---//

	/**
	 * Forces horizontal/vertical rendering mode.
	 *
	 * @return this bar instance for method chaining
	 * @implNote If you want automatic mode based on dimensions, don't call this.
	 */
	public DecoBar withHorizontalMode(boolean horizontal)
	{
		this.horizontalMode = horizontal;
		this.horizontalModeExplicit = true;
		return this;
	}

	/**
	 * Sets whether the bar icon direction should be swapped when rendered.
	 *
	 * @param swapIconDirection true to render the icon with its direction swapped, false to use the default direction
	 * @return this bar instance for method chaining
	 */
	public DecoBar withSwappedIconDirection(boolean swapIconDirection)
	{
		this.swapIconDirection = swapIconDirection;
		return this;
	}

	@Override
	public DecoBar withWidth(int width)
	{
		super.withWidth(width);
		autoDetectHorizontalMode();
		return this;
	}

	@Override
	public DecoBar withHeight(int height)
	{
		super.withHeight(height);
		autoDetectHorizontalMode();
		return this;
	}

	private void autoDetectHorizontalMode()
	{
		if(horizontalModeExplicit)
			return;
		this.horizontalMode = this.width > this.height;
	}

	public DecoBar withBackgroundLocation(ResLoc backgroundLocation, ResLoc iconBackgroundLocation)
	{
		this.backgroundLocation = backgroundLocation;
		this.iconBackgroundLocation = iconBackgroundLocation;
		return this;
	}

	public DecoBar withIconBackgroundLocation(ResLoc iconBackgroundLocation)
	{
		this.iconBackgroundLocation = iconBackgroundLocation;
		return this;
	}

	public DecoBar withIconLocation(ResLoc iconLocation)
	{
		this.iconLocation = iconLocation;
		return this;
	}

	public DecoBar withColors(IIColor colorTop, IIColor colorBottom)
	{
		this.colorTop = colorTop;
		this.colorBottom = colorBottom;
		return this;
	}

	public DecoBar withColor(IIColor color)
	{
		this.colorTop = this.colorBottom = color;
		return this;
	}

	public DecoBar withSmoothAnimation()
	{
		this.smoothAnimation = true;
		return this;
	}

	public DecoBar withLimits(int min, int max, Supplier<Integer> current)
	{
		this.minValue = min;
		this.maxValue = max;
		this.scaleMaximum = null;
		return withValueSupplier(current);
	}

	public DecoBar withMarkedLevel(int value)
	{
		return withMarkedLevel(() -> value);
	}

	public DecoBar withMarkedLevel(int value, IIColor color)
	{
		return withMarkedLevel(() -> value, color);
	}

	public DecoBar withMarkedLevel(IntSupplier value)
	{
		return withMarkedLevel(value, DecoColors.BAR_LEVEL);
	}

	public DecoBar withMarkedLevel(IntSupplier value, IIColor color)
	{
		markedLevels.add(Pair.of(value, color));
		return this;
	}

	public DecoBar withScaleMaximum(IntSupplier value)
	{
		scaleMaximum = value;
		return this;
	}

	public DecoBar withValueSupplier(Supplier<Integer> currentValue)
	{
		this.valueSupplier = currentValue;
		return this;
	}

	public DecoBar withValueTooltip(String text, BarTooltipFormat format, TextFormatting color)
	{
		return switch(format)
		{
			case VALUE -> this.withOnTooltip(
					decoBar -> Collections.singleton(I18n.format(IIReference.GUI_TOOLTIP_KEY+text, color.toString()+decoBar.getCurrentValue()+TextFormatting.RESET))
			);
			case VALUE_TO_MAX -> this.withOnTooltip(
					decoBar -> Collections.singleton(I18n.format(IIReference.GUI_TOOLTIP_KEY+text,
							color.toString()+decoBar.getCurrentValue()+TextFormatting.RESET,
							color.toString()+decoBar.getMaxValue()+TextFormatting.RESET
					))
			);
			case VALUE_WITH_LIMITS -> this.withOnTooltip(
					decoBar -> Collections.singleton(I18n.format(IIReference.GUI_TOOLTIP_KEY+text,
							color.toString()+decoBar.getCurrentValue()+TextFormatting.RESET,
							color.toString()+decoBar.getMinValue()+TextFormatting.RESET,
							color.toString()+decoBar.getMaxValue()+TextFormatting.RESET
					))
			);
		};
	}

	//--- Getters ---//

	public int getMinValue()
	{
		return minValue;
	}

	public int getMaxValue()
	{
		return scaleMaximum==null?maxValue: scaleMaximum.getAsInt();
	}

	public int getCurrentValue()
	{
		return valueSupplier.get();
	}

	/**
	 * Used by {@link DecoBarGroup}
	 *
	 * @return The background texture location for the bar
	 */
	ResourceLocation getIconBackgroundLocation()
	{
		return iconBackgroundLocation;
	}

	//--- Rendering ---//

	@Override
	protected boolean initialize()
	{
		if(smoothAnimation)
			interpolatedValue = valueSupplier.get();
		return true;
	}

	@Override
	protected void draw(int mouseX, int mouseY, float partialTicks)
	{
		bindAtlas();

		//Draw the bar background
		GlStateManager.enableBlend();
		IIDrawUtils draw = IIDrawUtils.startTexturedColored();
		drawBarBackground(draw);
		//Draw the icon with its background
		drawIcon(draw, true);
		draw.finish();


		//Disable textures for drawing the bar
		GlStateManager.disableTexture2D();
		GlStateManager.disableAlpha();
		GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
		GlStateManager.shadeModel(GL11.GL_SMOOTH);

		//Draw the bar gradient
		draw = IIDrawUtils.startColored();
		drawBarGradient(draw);
		draw.finish();

		//Re-enable textures
		GlStateManager.enableTexture2D();
		GlStateManager.shadeModel(GL11.GL_FLAT);
		GlStateManager.disableBlend();
		GlStateManager.enableAlpha();
	}

	void drawBarBackground(IIDrawUtils draw)
	{
		TextureAtlasSprite bgSprite = ClientUtils.getSprite(backgroundLocation);

		if(!horizontalMode)
			draw.drawConnectedTexColorRect(
					x, y+8, width, (((height&1)==0)?height: height+1)-8,
					IIColor.WHITE, 64, 64, 8, 8,
					bgSprite.getMinU(), bgSprite.getMaxU(),
					bgSprite.getMinV(), bgSprite.getMaxV()
			);
		else
			draw.drawConnectedTexColorRect(
					x, y, (((width&1)==0)?width: width+1)-8-9, height,
					IIColor.WHITE, 64, 64, 8, 8,
					bgSprite.getMinU(), bgSprite.getMaxU(),
					bgSprite.getMinV(), bgSprite.getMaxV()
			);
	}

	void drawBarGradient(IIDrawUtils draw)
	{
		//Interpolate the value, if smooth animation is enabled
		if(smoothAnimation)
			interpolatedValue = (int)Math.ceil(interpolatedValue+(getCurrentValue()-interpolatedValue)*0.1f);
		else
			interpolatedValue = getCurrentValue();

		int maximum = getMaxValue();
		double range = Math.max(1, maximum-(double)minValue);
		float fill = (float)MathHelper.clamp((interpolatedValue-(double)minValue)/range, 0, 1);
		if(!horizontalMode)
		{
			int totalHeight = getVerticalFillLength();
			float barHeight = MathHelper.floor(totalHeight*fill);
			draw.drawColorGradient(
					x+2, y+8+2+totalHeight-barHeight, width-4, (int)barHeight,
					colorTop, colorTop, colorBottom, colorBottom
			);
		}
		else
		{
			int totalWidth = getHorizontalFillLength();
			float barWidth = MathHelper.floor(totalWidth*fill);
			draw.drawColorGradient(
					x+2, y+2, (int)barWidth, height-4,
					colorBottom, colorTop, colorBottom, colorTop
			);
		}

		for(int i = 0; i < markedLevels.size(); i++)
		{
			Pair<IntSupplier, IIColor> level = markedLevels.get(i);
			drawMarkedLevel(draw, level.getLeft().getAsInt(), maximum, level.getRight());
		}
	}

	private void drawMarkedLevel(IIDrawUtils draw, int value, int maximum, IIColor color)
	{
		if(maximum <= minValue||value < minValue||value > maximum)
			return;

		double progress = (value-(double)minValue)/(maximum-(double)minValue);
		if(horizontalMode)
		{
			int fillWidth = getHorizontalFillLength();
			if(fillWidth > 0&&height > 4)
				draw.drawColorRect(x+2+(int)Math.round(progress*(fillWidth-1)), y+2, 1, height-4, color);
		}
		else
		{
			int fillHeight = getVerticalFillLength();
			if(fillHeight > 0&&width > 4)
				draw.drawColorRect(x+2, y+10+(int)Math.round((1-progress)*(fillHeight-1)), width-4, 1, color);
		}
	}

	void drawIcon(IIDrawUtils draw, boolean drawBackground)
	{
		if(iconLocation==null)
			return;

		if(!horizontalMode)
		{
			float iconX = swapIconDirection?x: (x+(width*0.5f));

			//Draw the icon background
			if(drawBackground)
			{
				TextureAtlasSprite iconBgSprite = ClientUtils.getSprite(iconBackgroundLocation);
				draw.drawConnectedTexColorRect(
						iconX-9, y-9, 18, 18, IIColor.WHITE,
						32, 32, 4, 4,
						iconBgSprite.getMinU(), iconBgSprite.getMaxU(),
						iconBgSprite.getMinV(), iconBgSprite.getMaxV()
				);
			}
			//and the icon
			TextureAtlasSprite iconSprite = ClientUtils.getSprite(iconLocation);
			draw.drawTexColorRect(
					iconX-8, y-8, 16, 16, IIColor.WHITE,
					iconSprite.getMinU(), iconSprite.getMaxU(),
					iconSprite.getMinV(), iconSprite.getMaxV()
			);
			return;
		}

		//Horizontal mode: draw icon on the right side of the bar, centered vertically
		float iconCX = swapIconDirection?(x-9): (x+width-9);
		float iconCY = y+(height*0.5f);

		if(drawBackground)
		{
			TextureAtlasSprite iconBgSprite = ClientUtils.getSprite(iconBackgroundLocation);
			draw.drawConnectedTexColorRect(
					iconCX-9, iconCY-9, 18, 18, IIColor.WHITE,
					32, 32, 4, 4,
					iconBgSprite.getMinU(), iconBgSprite.getMaxU(),
					iconBgSprite.getMinV(), iconBgSprite.getMaxV()
			);
		}

		TextureAtlasSprite iconSprite = ClientUtils.getSprite(iconLocation);
		draw.drawTexColorRect(
				iconCX-8, iconCY-8, 16, 16, IIColor.WHITE,
				iconSprite.getMinU(), iconSprite.getMaxU(),
				iconSprite.getMinV(), iconSprite.getMaxV()
		);
	}

	private int getHorizontalFillLength()
	{
		return ((width+1)&~1)-4-8-9;
	}

	private int getVerticalFillLength()
	{
		return ((height+1)&~1)-4-8;
	}

	@Override
	public void cleanup()
	{

	}

	public enum BarTooltipFormat
	{
		VALUE,
		VALUE_TO_MAX,
		VALUE_WITH_LIMITS,
	}
}
