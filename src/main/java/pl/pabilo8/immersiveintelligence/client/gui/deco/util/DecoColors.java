package pl.pabilo8.immersiveintelligence.client.gui.deco.util;

import pl.pabilo8.immersiveintelligence.common.util.IIColor;
import pl.pabilo8.immersiveintelligence.common.util.IIReference;

/**
 * Colors commonly used inside {@link pl.pabilo8.immersiveintelligence.client.gui.deco.DecoGui}.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @ii-approved 0.3.1
 * @since 13.02.2026
 */
public class DecoColors
{
	public static final IIColor TEXT = IIColor.fromHex("afafaf");
	public static final IIColor TEXT_HOVERED = IIColor.fromHex("cfcfcf");
	public static final IIColor TEXT_PRESSED = IIReference.COLOR_IMMERSIVE_ORANGE;
	public static final IIColor TEXT_DISABLED = IIColor.BLACK;

	public static final IIColor TEXT_BRASS = IIColor.fromPackedRGB(0xd99747);

	public static final IIColor BACKGROUND = IIColor.fromHex("efefef");
	public static final IIColor BACKGROUND_HOVERED = IIColor.WHITE;
	public static final IIColor BACKGROUND_PRESSED = IIColor.MC_GRAY;
	public static final IIColor BACKGROUND_DISABLED = IIColor.MC_GRAY;

	public static final IIColor H1 = IIColor.fromPackedRGB(0x0a0a0a);
	public static final IIColor H2 = IIColor.fromPackedRGB(0x1a1a1a);

	public final static IIColor IN = IIColor.fromPackedRGB(0x4c7bb1);
	public final static IIColor OUT = IIColor.fromPackedRGB(0xffb515);

	public static final IIColor POWER1 = IIColor.fromPackedRGB(0xb37e28);
	public static final IIColor POWER2 = IIColor.fromPackedRGB(0x663f26);

	public final static IIColor TORQUE1 = IIColor.fromPackedRGB(0x4e5e36);
	public final static IIColor TORQUE2 = IIColor.fromPackedRGB(0x314a1d);

	public final static IIColor SPEED1 = IIColor.fromPackedRGB(0x5e443d);
	public final static IIColor SPEED2 = IIColor.fromPackedRGB(0x49211d);

	public final static IIColor TEMPERATURE1 = IIColor.fromPackedRGB(0x64392a);
	public final static IIColor TEMPERATURE2 = IIColor.fromPackedRGB(0xa7aab0);

	public static final IIColor ACTION_CLEAR = IIColor.fromPackedRGB(0x8a7568);
	public static final IIColor ACTION_DUPLICATE = IIColor.fromPackedRGB(0x7c8a6d);
	public static final IIColor ACTION_ADD = IIColor.fromPackedRGB(0x778a78);
	public static final IIColor ACTION_REMOVE = IIColor.fromPackedRGB(0x8a6865);
	public static final IIColor ACTION_EDIT = IIColor.fromPackedRGB(0x8a7d67);
	public static final IIColor ACTION_ACCEPT = IIColor.fromPackedRGB(0x5e705f);
	public static final IIColor ACTION_REJECT = IIColor.fromPackedRGB(0x775957);

	public static final IIColor ARMOR_INTEGRITY_1 = IIColor.fromPackedRGB(0x6b6b6b);
	public static final IIColor ARMOR_INTEGRITY_2 = IIColor.fromPackedRGB(0x3c3c3c);
	public static final IIColor REACTIVE_ARMOR_INTEGRITY_1 = IIColor.fromPackedRGB(0x536369);
	public static final IIColor REACTIVE_ARMOR_INTEGRITY_2 = IIColor.fromPackedRGB(0x30383b);
	public static final IIColor STRUCTURAL_INTEGRITY_1 = IIColor.fromPackedRGB(0x79675a);
	public static final IIColor STRUCTURAL_INTEGRITY_2 = IIColor.fromPackedRGB(0x4a3035);

	public static final IIColor GRADIENT1 = IIColor.fromPackedRGB(0xb51500);
	public static final IIColor GRADIENT2 = IIColor.fromPackedRGB(0x600b00);

	public static final IIColor BAR_LEVEL = IIColor.fromHex("afafaf");
	public static final IIColor BAR_LEVEL_CRITICAL = IIColor.fromHex("724333");
}
