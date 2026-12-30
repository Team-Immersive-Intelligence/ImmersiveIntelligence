package pl.pabilo8.immersiveintelligence.common.util.multiblock.util;

import net.minecraft.util.EnumFacing;
import pl.pabilo8.immersiveintelligence.common.util.ISerializableEnum;

/**
 * Defines a face relative to the horizontal facing of a multiblock.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 23.12.2026
 */
public enum MultiblockLocalFacing implements ISerializableEnum
{
	NONE,
	CLOCKWISE_90,
	CLOCKWISE_180,
	COUNTERCLOCKWISE_90,
	UP,
	DOWN;

	/**
	 * Gets the world face of a port or trigger.
	 */
	public EnumFacing apply(EnumFacing facing, boolean mirrored)
	{
		return switch(this)
		{
			case NONE -> facing;
			case CLOCKWISE_90 -> mirrored?facing.rotateYCCW(): facing.rotateY();
			case CLOCKWISE_180 -> facing.getOpposite();
			case COUNTERCLOCKWISE_90 -> mirrored?facing.rotateY(): facing.rotateYCCW();
			case UP -> EnumFacing.UP;
			case DOWN -> EnumFacing.DOWN;
		};
	}
}
