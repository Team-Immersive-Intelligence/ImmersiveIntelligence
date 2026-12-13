package pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.tileentity;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.multiblock.MultiblockCokeBattery;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT.SyncEvents;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.TileEntityMultiblockIIBase;

import javax.annotation.Nonnull;

/**
 * @author Avalon (avalon@iiteam.net)
 * @since 13.11.2026
 */

public class TileEntityCokeBattery extends TileEntityMultiblockIIBase<TileEntityCokeBattery>
{
	private static final int OVEN_COUNT = 6;
	public static final int OUTPUT_ANIMATION_TICKS = 41;

	@SyncNBT(events = {SyncEvents.TILE_CUSTOM1, SyncEvents.TILE_RECIPE_CHANGED})
	public int ovenActiveMask = 0;

	@SyncNBT(events = {SyncEvents.TILE_CUSTOM1, SyncEvents.TILE_RECIPE_CHANGED})
	public int[] ovenOutputStartTicks = {-1, -1, -1, -1, -1, -1};

	public TileEntityCokeBattery()
	{
		super(MultiblockCokeBattery.INSTANCE);
	}

	@Override
	protected void dummyCleanup()
	{
	}

	@Override
	protected void onUpdate()
	{
		if(world==null||world.isRemote||isDummy())
			return;

		int worldTime = (int)world.getTotalWorldTime();
		boolean outputFinished = false;
		for(int i = 0; i < OVEN_COUNT; i++)
			if(ovenOutputStartTicks[i] >= 0&&worldTime-ovenOutputStartTicks[i] >= OUTPUT_ANIMATION_TICKS)
			{
				ovenOutputStartTicks[i] = -1;
				outputFinished = true;
			}

		if(outputFinished)
			updateTileForEvent(SyncEvents.TILE_CUSTOM1);
	}

	public void setOvenActive(int oven, boolean active)
	{
		checkOvenIndex(oven);
		if(world==null||world.isRemote||isDummy()||isOvenActive(oven)==active)
			return;

		ovenActiveMask = active?(ovenActiveMask|(1<<oven)): (ovenActiveMask&~(1<<oven));
		updateTileForEvent(SyncEvents.TILE_CUSTOM1);
	}

	public void startOvenOutputAnimation(int oven)
	{
		checkOvenIndex(oven);
		if(world==null||world.isRemote||isDummy())
			return;

		ovenActiveMask &= ~(1<<oven);
		ovenOutputStartTicks[oven] = (int)world.getTotalWorldTime();
		updateTileForEvent(SyncEvents.TILE_CUSTOM1);
	}

	public boolean isOvenActive(int oven)
	{
		checkOvenIndex(oven);
		return (ovenActiveMask&(1<<oven)) != 0;
	}

	public float getOvenOutputProgress(int oven, float partialTicks)
	{
		checkOvenIndex(oven);
		if(world==null||ovenOutputStartTicks[oven] < 0)
			return -1;

		float elapsed = (int)world.getTotalWorldTime()-ovenOutputStartTicks[oven]+partialTicks;
		return Math.min(elapsed/OUTPUT_ANIMATION_TICKS, 1f);
	}

	private static void checkOvenIndex(int oven)
	{
		if(oven < 0||oven >= OVEN_COUNT)
			throw new IndexOutOfBoundsException("Coke Battery oven index must be between 0 and 5: "+oven);
	}

	@Override
	public void readCustomNBT(@Nonnull NBTTagCompound nbt, boolean descPacket)
	{
		super.readCustomNBT(nbt, descPacket);
		if(ovenOutputStartTicks==null||ovenOutputStartTicks.length!=OVEN_COUNT)
			ovenOutputStartTicks = new int[]{-1, -1, -1, -1, -1, -1};
	}

	@Override
	public boolean isStackValid(int slot, ItemStack stack)
	{
		return false;
	}
}
