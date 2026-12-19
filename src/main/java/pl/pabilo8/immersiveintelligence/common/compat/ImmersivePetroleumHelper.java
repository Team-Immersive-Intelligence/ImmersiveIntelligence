package pl.pabilo8.immersiveintelligence.common.compat;

import blusunrize.immersiveengineering.api.ManualHelper;
import blusunrize.immersiveengineering.api.ManualPageMultiblock;
import blusunrize.immersiveengineering.api.MultiblockHandler;
import blusunrize.immersiveengineering.api.MultiblockHandler.IMultiblock;
import blusunrize.immersiveengineering.api.tool.ConveyorHandler;
import blusunrize.immersiveengineering.api.tool.ConveyorHandler.ConveyorDirection;
import blusunrize.immersiveengineering.api.tool.ConveyorHandler.IConveyorBelt;
import blusunrize.immersiveengineering.client.ClientUtils;
import blusunrize.immersiveengineering.client.models.ModelConveyor;
import blusunrize.immersiveengineering.common.Config;
import blusunrize.immersiveengineering.common.blocks.ItemBlockIESlabs;
import blusunrize.immersiveengineering.common.blocks.TileEntityMultiblockPart;
import blusunrize.immersiveengineering.common.blocks.metal.TileEntityConveyorBelt;
import blusunrize.immersiveengineering.common.util.ItemNBTHelper;
import blusunrize.immersiveengineering.common.util.chickenbones.Matrix4;
import blusunrize.lib.manual.IManualPage;
import blusunrize.lib.manual.ManualInstance.ManualEntry;
import blusunrize.lib.manual.ManualInstance.ManualLink;
import flaxbeard.immersivepetroleum.api.crafting.LubricantHandler;
import flaxbeard.immersivepetroleum.api.crafting.LubricatedHandler;
import flaxbeard.immersivepetroleum.api.crafting.LubricatedHandler.LubricatedTileInfo;
import flaxbeard.immersivepetroleum.api.energy.FuelHandler;
import flaxbeard.immersivepetroleum.api.event.SchematicPlaceBlockPostEvent;
import flaxbeard.immersivepetroleum.api.event.SchematicRenderBlockEvent;
import flaxbeard.immersivepetroleum.common.IPContent;
import flaxbeard.immersivepetroleum.common.blocks.ItemBlockIPBase;
import flaxbeard.immersivepetroleum.common.blocks.metal.BlockTypes_Dummy;
import flaxbeard.immersivepetroleum.common.entity.EntitySpeedboat;
import flaxbeard.immersivepetroleum.common.items.ItemProjector;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Tuple;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.FluidTankProperties;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidTankProperties;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import pl.pabilo8.immersiveintelligence.ImmersiveIntelligence;
import pl.pabilo8.immersiveintelligence.api.DecontaminatorHandler;
import pl.pabilo8.immersiveintelligence.api.VehicleFuelHandler;
import pl.pabilo8.immersiveintelligence.client.manual.IIManualPage;
import pl.pabilo8.immersiveintelligence.client.util.amt.AMTUtils;
import pl.pabilo8.immersiveintelligence.common.IILogger;
import pl.pabilo8.immersiveintelligence.common.util.block.ItemBlockIISlabs;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.EasyNBT;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.MultiblockStuctureBase;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.List;
import java.util.Map.Entry;

public class ImmersivePetroleumHelper extends IICompatModule
{
	public static final ResourceLocation CAPABILITY_RES = new ResourceLocation(ImmersiveIntelligence.MODID, "fluid_handler");

	@Override
	public void preInit()
	{

	}

	@Override
	public String getName()
	{
		return "ImmersivePetroleum";
	}


	@Override
	public void registerRecipes()
	{
		//Await lubricant registration
	}

	//--- Machine Lubrication ---//

	@Override
	public void loadComplete()
	{
		for(Fluid fluid : FluidRegistry.getRegisteredFluids().values())
		{
			int amount = LubricantHandler.getLubeAmount(fluid);
			if(amount > 0)
				DecontaminatorHandler.register(fluid.getName(), new LubricationTreatment(amount));
		}
	}

	/**
	 * Uses the drone's entire lubricant supply to service one machine.
	 *
	 * @author Pabilo8 (pabilo@iiteam.net)
	 * @since 19.12.2026
	 */
	private static class LubricationTreatment implements DecontaminatorHandler.Treatment
	{
		private final int amount;

		private LubricationTreatment(int amount)
		{
			this.amount = amount;
		}

		@Override
		public BlockPos getSurface(World world, BlockPos column)
		{
			//Include transparent machines
			return world.getPrecipitationHeight(column).down();
		}

		@Nullable
		private TileEntity getMachine(World world, BlockPos pos, IBlockState state)
		{
			if(!state.getBlock().hasTileEntity(state)||!world.isBlockLoaded(pos))
				return null;
			TileEntity tile = world.getTileEntity(pos);
			if(tile instanceof TileEntityMultiblockPart<?> part)
			{
				TileEntityMultiblockPart<?> master = part.master();
				if(!part.formed||master==null||!master.formed||master.isDummy())
					return null;
				//Select the master column
				if(master.getPos().getX()!=pos.getX()||master.getPos().getZ()!=pos.getZ())
					return null;
				tile = master;
			}
			if(tile==null||tile.isInvalid()||LubricatedHandler.getHandlerForTile(tile)==null||!pos.equals(getSurface(world, pos)))
				return null;

			//Skip lubricated machines
			int dimension = world.provider.getDimension();
			for(LubricatedTileInfo info : LubricatedHandler.lubricatedTiles)
				if(info.world==dimension&&info.pos.equals(tile.getPos())&&info.ticks > 0)
					return null;
			return tile;
		}

		@Override
		public boolean matches(World world, BlockPos pos, IBlockState state)
		{
			return getMachine(world, pos, state)!=null;
		}

		@Override
		public int getDose(int available)
		{
			return available;
		}

		@Override
		public boolean apply(WorldServer world, BlockPos pos, IBlockState state, int dose)
		{
			if(dose <= 0)
				return false;
			TileEntity machine = getMachine(world, pos, state);
			if(machine==null)
				return false;
			//Four ticks per unit
			int ticks = (int)MathHelper.clamp(4d*dose/amount, 1, Integer.MAX_VALUE);
			return LubricatedHandler.lubricateTile(machine, ticks);
		}
	}

	//--- Module Initialisation ---//

	@Override
	public void init()
	{
		//for compat that requires events
		MinecraftForge.EVENT_BUS.register(this);
		Config.manual_bool.put("petroleumHere", true);
		petroleum = true;
	}

	@Override
	public void postInit()
	{
		try
		{
			Field motorboatAmountTick1 = FuelHandler.class.getDeclaredField("motorboatAmountTick");
			motorboatAmountTick1.setAccessible(true);
			Object motorboatAmountTick = motorboatAmountTick1.get(null);
			HashMap<String, Integer> map = (HashMap<String, Integer>)motorboatAmountTick;
			Fluid[] a = map.keySet().stream().map(FluidRegistry::getFluid).toArray(Fluid[]::new);
			motorboatAmountTick1.setAccessible(false);
			VehicleFuelHandler.addVehicle(EntitySpeedboat.class, a);
		} catch(NoSuchFieldException|IllegalAccessException ignored)
		{
			IILogger.info("Failed to add IP Motorboat fuel station compat!");
		}

	}

	@SubscribeEvent
	public void onAttachCapabilities(AttachCapabilitiesEvent<Entity> event)
	{
		if(event.getObject() instanceof EntitySpeedboat)
		{
			if(!event.getCapabilities().containsKey(CAPABILITY_RES))
				event.addCapability(CAPABILITY_RES, new SpeedboatFluidCapability((EntitySpeedboat)event.getObject()));
		}
	}

	@SideOnly(Side.CLIENT)
	@SubscribeEvent
	public void onSchematicRenderBlock(SchematicRenderBlockEvent event)
	{
		IMultiblock mb = event.getMultiblock();
		ItemStack stack = event.getItemStack();

		if(mb instanceof MultiblockStuctureBase)
			if(stack.getItem() instanceof ItemBlockIESlabs||stack.getItem() instanceof ItemBlockIISlabs)
			{
				Block block = ((ItemBlock)stack.getItem()).getBlock();
				GlStateManager.pushMatrix();
				GlStateManager.scale(0.5f, 0.5f, 0.5f);
				GlStateManager.translate(-0.5f, -0.5f, 0.5f);
				GlStateManager.enableBlend();
				AMTUtils.getBRD().renderBlockBrightness(block.getStateFromMeta(stack.getMetadata()), 1f);
				GlStateManager.popMatrix();
				event.setCanceled(true);
			}
			else if(stack.getItem() instanceof ItemBlockIPBase&&((ItemBlockIPBase)stack.getItem()).getBlock()==IPContent.blockDummy)
			{
				switch((BlockTypes_Dummy)IPContent.blockDummy.enumValues[stack.getItemDamage()])
				{
					case CONVEYOR:
					{
						GlStateManager.pushMatrix();

						Tuple<ResourceLocation, EnumFacing> entry = ((MultiblockStuctureBase<?>)mb).getConveyorKey(event.getH(), event.getL(), event.getW(), EnumFacing.SOUTH);
						EnumFacing facing = entry.getSecond().getOpposite();
						IConveyorBelt conv = ConveyorHandler.functionRegistry.get(entry.getFirst()).apply(null);

						Tessellator tessellator = Tessellator.getInstance();
						BufferBuilder buf = tessellator.getBuffer();
						List<BakedQuad> quads = ModelConveyor.getBaseConveyor(facing, 1, new Matrix4(facing), ConveyorDirection.HORIZONTAL,
								ClientUtils.getSprite(conv.getActiveTexture()), new boolean[]{true, true}, new boolean[]{true, true}, null, 0);

						quads = conv.modifyQuads(quads, null, facing);
						GlStateManager.color(1f, 1f, 1f, 0.2f);
						GlStateManager.scale(0.5, 0.5, 0.5);
						GlStateManager.translate(-0.5, -0.5, -0.5);

						for(BakedQuad bakedquad : quads)
						{
							GlStateManager.enableBlend();
							buf.begin(7, DefaultVertexFormats.ITEM);
							buf.addVertexData(bakedquad.getVertexData());
							Vec3i vec3i = bakedquad.getFace().getDirectionVec();
							buf.putNormal((float)vec3i.getX(), (float)vec3i.getY(), (float)vec3i.getZ());
							tessellator.draw();
						}

						GlStateManager.popMatrix();

						event.setCanceled(true);
					}
					case PIPE:
						break;
				}
			}
	}

	@SubscribeEvent
	public void handleConveyorPlace(SchematicPlaceBlockPostEvent event)
	{
		IMultiblock mb = event.getMultiblock();
		if(mb.getUniqueName().startsWith("II:"))
		{
			//IBlockState state = event.getBlockState();
			TileEntity te = event.getWorld().getTileEntity(event.getPos());

			if(te instanceof TileEntityConveyorBelt)
			{
				TileEntityConveyorBelt conveyor = (TileEntityConveyorBelt)te;
				EnumFacing facing = null;
				ResourceLocation rl = null;

				if(mb instanceof MultiblockStuctureBase)
				{
					Tuple<ResourceLocation, EnumFacing> key = ((MultiblockStuctureBase<?>)mb).getConveyorKey(event.getH(), event.getL(), event.getW(), event.getRotate());
					rl = key.getFirst();
					facing = key.getSecond();
				}

				if(rl==null)
					rl = new ResourceLocation("immersiveengineering", "conveyor");
				if(facing==null)
					facing = event.getRotate();

				IConveyorBelt subType = ConveyorHandler.getConveyor(rl, conveyor);
				conveyor.setConveyorSubtype(subType);
				conveyor.setFacing(facing.getOpposite());

			}
		}

	}

	static class SpeedboatFluidCapability implements IFluidHandler, ICapabilityProvider
	{
		EntitySpeedboat boat;

		SpeedboatFluidCapability(EntitySpeedboat boat)
		{
			this.boat = boat;
		}

		@Override
		public int fill(FluidStack resource, boolean doFill)
		{
			if(resource==null)
				return 0;

			FluidTank tank = getTank();
			int i = tank.fill(resource, doFill);
			if(i > 0)
			{
				boat.setContainedFluid(tank.getFluid());
			}
			return i;
		}

		@Override
		public FluidStack drain(FluidStack resource, boolean doDrain)
		{
			if(resource==null)
				return null;
			return this.drain(resource.amount, doDrain);
		}

		@Override
		public FluidStack drain(int maxDrain, boolean doDrain)
		{
			FluidTank tank = getTank();
			FluidStack f = tank.drain(maxDrain, doDrain);
			if(f!=null&&f.amount > 0)
			{
				boat.setContainedFluid(tank.getFluid());
			}
			return f;
		}

		@Override
		public IFluidTankProperties[] getTankProperties()
		{
			return new FluidTankProperties[]{new FluidTankProperties(boat.getContainedFluid(), boat.getMaxFuel(), true, true)};
		}

		@Override
		public boolean hasCapability(@Nonnull Capability<?> capability, @Nonnull EnumFacing enumFacing)
		{
			return capability==CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY;
		}

		@Nullable
		@Override
		public <T> T getCapability(@Nonnull Capability<T> capability, @Nonnull EnumFacing enumFacing)
		{
			return capability==CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY?(T)this: null;
		}

		public FluidTank getTank()
		{
			return new FluidTank(boat.getContainedFluid(), boat.getMaxFuel());
		}
	}

	//--- Manual Helper ---//

	/**
	 * @return true if the item is a projector
	 */
	public static boolean isProjector(ItemStack slotStack)
	{
		return slotStack.getItem() instanceof ItemProjector;
	}

	/**
	 * @return a multiblock itemstack if the item is a projector with a set blueprint, or the projector item back
	 */
	@SideOnly(Side.CLIENT)
	@Nonnull
	public static ManualLink getManualLinkForProjector(ItemStack projectorStack)
	{
		//Get the multiblock name from NBT
		String name = ItemNBTHelper.getString(projectorStack, "multiblock");

		//Find the multiblock in registry
		IMultiblock found = MultiblockHandler.getMultiblocks().stream()
				.filter(mb -> mb.getUniqueName().equals(name))
				.findFirst()
				.orElseGet(() -> null);

		//Find the multiblock page
		if(found!=null)
			for(Entry<String, ManualEntry> entry : ManualHelper.getManual().manualContents.entries())
			{
				IManualPage[] pages = entry.getValue().getPages();
				for(int i = 0; i < pages.length; i++)
				{
					IManualPage page = pages[i];
					//Check if multiblock on the page is the one needed
					if(page instanceof ManualPageMultiblock mbPage)
					{
						IMultiblock multiblock = ReflectionHelper.getPrivateValue(ManualPageMultiblock.class, mbPage, "multiblock");
						if(multiblock==found)
							return new ManualLink(entry.getValue().getName(), i);
					}
					//Search all objects on the page
					if(page instanceof IIManualPage iiPage)
					{
						EasyNBT easyNBT = iiPage.provideManualData();
						if(easyNBT!=null&&easyNBT.getString("lastMultiblock").equals(name))
							return new ManualLink(entry.getValue().getName(), i);
					}
				}
			}

		//Fallback to the projector page
		return ManualHelper.getManual().getManualLink(new ItemStack(projectorStack.getItem()));
	}
}
