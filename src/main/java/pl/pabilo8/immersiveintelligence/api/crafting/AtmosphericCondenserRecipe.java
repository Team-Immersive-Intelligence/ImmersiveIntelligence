package pl.pabilo8.immersiveintelligence.api.crafting;

import lombok.Getter;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import pl.pabilo8.immersiveintelligence.api.crafting.recipe.IIMultiblockRecipe;
import pl.pabilo8.immersiveintelligence.api.crafting.recipe.IIRecipeLayout;
import pl.pabilo8.immersiveintelligence.api.crafting.recipe.IIRecipeLayoutBuilder;
import pl.pabilo8.immersiveintelligence.common.util.IIReference;
import pl.pabilo8.immersiveintelligence.common.util.ResLoc;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Defines the gases collected by an atmospheric condenser in one dimension type.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 16.12.2026
 */
public class AtmosphericCondenserRecipe extends IIMultiblockRecipe
{
	public static final ResLoc IMAGE_DIRECTORY = IIReference.RES_TEXTURES_GUI.with("re/");
	public static final ResLoc GENERIC_IMAGE = IMAGE_DIRECTORY.with("generic.png");

	public final FluidStack[] fluidOutputs;
	public final ResLoc image;
	private final String dimension;
	@Getter
	private String translatedDimensionName;

	public AtmosphericCondenserRecipe(@Nonnull String dimension, FluidStack first, FluidStack second, FluidStack third,
									  int energyPerTick, int totalTicks, @Nullable ResLoc image)
	{
		super(dimension);
		this.dimension = dimension;
		this.fluidOutputs = new FluidStack[]{first.copy(), second.copy(), third.copy()};
		this.image = image==null?GENERIC_IMAGE: image;
		setTimeAndEnergy(totalTicks, energyPerTick*totalTicks);
		completeRegistration(dimension);
	}

	@SideOnly(Side.CLIENT)
	@Override
	protected void loadClientSideContent()
	{
		super.loadClientSideContent();
		String dimensionKey = "ii.gui.atmospheric_condenser.dimension."+dimension;
		this.translatedDimensionName = I18n.hasKey(dimensionKey)?I18n.format(dimensionKey): dimension;
	}

	@Override
	protected IIRecipeLayout initRecipeLayout()
	{
		return new IIRecipeLayoutBuilder(152, 64)
				.withInfo(2, 2, 80, translatedDimensionName==null?getName(): translatedDimensionName)
				.withMultiblockModel(12, 8, 48, 48, "default")
				.withOutputFluidTank(84, 3, fluidOutputs[0])
				.withOutputFluidTank(108, 3, fluidOutputs[1])
				.withOutputFluidTank(132, 3, fluidOutputs[2])
				.withTimeInfo()
				.withPowerInfo()
				.build();
	}
}
