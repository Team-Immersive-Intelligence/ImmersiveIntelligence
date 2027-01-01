package pl.pabilo8.immersiveintelligence.common.item.tools;

import blusunrize.immersiveengineering.client.ClientUtils;
import blusunrize.immersiveengineering.client.models.IOBJModelCallback;
import blusunrize.immersiveengineering.common.util.ItemNBTHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.util.FakePlayer;
import pl.pabilo8.immersiveintelligence.client.ClientEventHandler;
import pl.pabilo8.immersiveintelligence.client.ClientProxy;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Factions;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.DiplomacyHandler;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.OwnerIdentity;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.property.IOwnableProperty;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.property.chunk.chunk.IChunkOwnership;
import pl.pabilo8.immersiveintelligence.common.util.item.IICategory;
import pl.pabilo8.immersiveintelligence.common.util.item.IIItemEnum.IIItemProperties;
import pl.pabilo8.immersiveintelligence.common.util.item.ItemIIBase;

import javax.annotation.Nonnull;

/**
 * Starts a faction claim on a property.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 30.12.2026
 */
@IIItemProperties(category = IICategory.TOOLS)
public class ItemIIBattleStandard extends ItemIIBase implements IOBJModelCallback<ItemStack>
{
	public static final String FACTION_TAG = "faction";

	public ItemIIBattleStandard()
	{
		super("battle_standard", 1);
	}

	@Nonnull
	@Override
	public EnumActionResult onItemUseFirst(EntityPlayer player, World world, BlockPos pos, EnumFacing side,
										   float hitX, float hitY, float hitZ, EnumHand hand)
	{
		TileEntity tile = world.getTileEntity(pos);
		if(!Factions.enableFactions||!(tile instanceof IOwnableProperty))
			return EnumActionResult.PASS;
		if(!world.isRemote)
			DiplomacyHandler.getInstance(false).startPropertyClaim(player, (IOwnableProperty)tile);
		return EnumActionResult.SUCCESS;
	}

	@Override
	public void onUpdate(ItemStack stack, World world, Entity entity, int slot, boolean selected)
	{
		super.onUpdate(stack, world, entity, slot, selected);
		if(world.isRemote&&Factions.enableFactions&&entity==ClientUtils.mc().player)
		{
			EntityPlayer player = (EntityPlayer)entity;
			if((stack==player.getHeldItemMainhand()||stack==player.getHeldItemOffhand())&&ClientProxy.keybindFactionOverlay.isPressed())
				ClientEventHandler.showFactionOverlay = !ClientEventHandler.showFactionOverlay;
		}
	}

	@Override
	public void onCreated(ItemStack stack, World world, EntityPlayer player)
	{
		super.onCreated(stack, world, player);
		if(world.isRemote||!Factions.enableFactions)
			return;
		OwnerIdentity owner = craftingOwner(DiplomacyHandler.getInstance(false), world, player);
		ItemNBTHelper.setString(stack, FACTION_TAG, owner==null||owner.isInvalid()?
				DiplomacyHandler.NEUTRAL_UUID.toString(): owner.getStringUUID());
	}

	private static OwnerIdentity craftingOwner(DiplomacyHandler diplomacy, World world, EntityPlayer player)
	{
		if(!(player instanceof FakePlayer))
			return diplomacy.getOwnerIdentityForEntity(player);

		//A machine must not create a personal faction for its simulated player.
		BlockPos pos = player.getPosition();
		Chunk chunk = world.getChunkProvider().getLoadedChunk(pos.getX()>>4, pos.getZ()>>4);
		if(chunk==null)
			return null;
		TileEntity tile = chunk.getTileEntityMap().get(pos);
		if(tile instanceof IOwnableProperty)
		{
			IOwnableProperty master = ((IOwnableProperty)tile).master();
			if(master!=null&&master.isValid()&&master.getOwnerIdentity()!=null)
				return master.getOwnerIdentity();
		}
		IChunkOwnership ownership = diplomacy.getChunkOwnership(chunk);
		return ownership==null?null: ownership.getOwner();
	}
}
