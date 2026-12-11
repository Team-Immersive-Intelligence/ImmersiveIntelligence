package pl.pabilo8.immersiveintelligence.common.entity.tactile;

import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IMirrorAble;
import blusunrize.immersiveengineering.common.blocks.TileEntityMultiblockPart;
import blusunrize.immersiveengineering.common.util.chickenbones.Matrix4;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.*;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import pl.pabilo8.immersiveintelligence.client.util.amt.AMTLoader;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Graphics;
import pl.pabilo8.immersiveintelligence.common.util.ResLoc;
import pl.pabilo8.immersiveintelligence.common.util.amt.AMTModelHeader;
import pl.pabilo8.immersiveintelligence.common.util.amt.IIAnimation;
import pl.pabilo8.immersiveintelligence.common.util.amt.IIAnimationCollisionMap;
import pl.pabilo8.immersiveintelligence.common.util.amt.TactileTransform;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.OwnerIdentity;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.MultiblockStuctureBase;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.*;
import java.util.Map.Entry;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * A generic dynamic collision box (AABB) handler used by various tile entities.<br>
 * Designed to support multiblocks.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @updated 27.09.2026
 * @since 11.10.2023
 */
public class TactileManager
{
	//--- Animation Cache ---//
	private static final Map<ResLoc, AMTModelHeader> HEADERS = new HashMap<>();
	private static final Map<ResLoc, IIAnimation> ANIMATIONS = new HashMap<>();
	private static final Map<ResLoc, SourceData> SOURCE_CACHE = new HashMap<>();

	private static final String CATEGORY_BASE = "base";

	//Final values
	private final ResLoc baseAabbLoc;
	private final Map<String, ResLoc> aabbLocations;
	private final ITactileListener listener;
	private final ArrayList<EntityAMTTactile> entities;
	private final Set<EntityAMTTactile> managedEntities;
	private final Map<String, EntityAMTTactile> entitiesByName;
	private final Map<EntityAMTTactile, TactileTransform> entityTransforms;
	private final HashMap<ResLoc, IIAnimationCollisionMap> animations;
	private EntityAMTTactile[] partArray = new EntityAMTTactile[0];
	@Nullable
	private EntityTactileLivingBase livingEntity;
	@Nullable
	private Vec3d livingEntityPosition;

	//Reloadable values
	private boolean initialized = false;
	private final Supplier<World> worldSupplier;
	private final Supplier<BlockPos> posSupplier;
	private final Supplier<EnumFacing> facingSupplier;
	private final Supplier<Boolean> mirroredSupplier;
	private final boolean trackWithoutCollisions;

	/**
	 * Constructor from an AABB file
	 */
	public TactileManager(ResLoc aabbLoc, ITactileListener listener, Supplier<World> worldSupplier, Supplier<BlockPos> posSupplier,
						  Supplier<EnumFacing> facingSupplier, Supplier<Boolean> mirroredSupplier)
	{
		this.baseAabbLoc = aabbLoc;
		this.aabbLocations = new LinkedHashMap<>();
		this.aabbLocations.put(CATEGORY_BASE, baseAabbLoc);
		this.listener = listener;

		this.worldSupplier = worldSupplier;
		this.posSupplier = posSupplier;
		this.facingSupplier = facingSupplier;
		this.mirroredSupplier = mirroredSupplier;
		this.trackWithoutCollisions = false;

		//Initialize storage
		entities = new ArrayList<>();
		managedEntities = Collections.newSetFromMap(new IdentityHashMap<>());
		entitiesByName = new HashMap<>();
		entityTransforms = new IdentityHashMap<>();
		animations = new HashMap<>();
	}

	/**
	 * Multiblock constructor.
	 *
	 * @param multiblock multiblock with an AABB file
	 */
	public <T extends TileEntityMultiblockPart<T> & ITactileListener> TactileManager(MultiblockStuctureBase<T> multiblock, T listener)
	{
		this(multiblock, listener, false);
	}

	/**
	 * Keeps animated part positions available when tactile collisions are disabled.
	 */
	public <T extends TileEntityMultiblockPart<T> & ITactileListener> TactileManager(MultiblockStuctureBase<T> multiblock, T listener,
																					 boolean trackWithoutCollisions)
	{
		this.baseAabbLoc = multiblock.getAABBFileLocation();
		this.trackWithoutCollisions = trackWithoutCollisions;
		this.aabbLocations = new LinkedHashMap<>();
		this.aabbLocations.put(CATEGORY_BASE, baseAabbLoc);
		this.listener = listener;

		this.worldSupplier = listener::getWorld;
		this.posSupplier = listener::getPos;
		this.facingSupplier = listener::getFacing;
		if(listener instanceof IMirrorAble)
		{
			IMirrorAble mirrorAble = (IMirrorAble)listener;
			this.mirroredSupplier = mirrorAble::getIsMirrored;
		}
		else
			this.mirroredSupplier = null;

		//Initialize storage
		entities = new ArrayList<>();
		managedEntities = Collections.newSetFromMap(new IdentityHashMap<>());
		entitiesByName = new HashMap<>();
		entityTransforms = new IdentityHashMap<>();
		animations = new HashMap<>();
	}

	/**
	 * Add or override an additional AABB/header source.
	 * Passing null marks the category as "do not load".
	 */
	public void setAdditionalModel(@Nullable String category, @Nullable ResLoc location)
	{
		if(category==null||category.isEmpty())
			return;

		if(Objects.equals(aabbLocations.put(category, location), location))
			return;
		resetEntities();
	}

	/**
	 * Load the header file.<br>
	 * Animations are loaded and cached dynamically by {@link #update(ResLoc, float)}.
	 *
	 * @return true if the handler was initialized successfully (now or in a previous run), false otherwise
	 */
	private boolean init()
	{
		//:(
		if(worldSupplier.get().isRemote)
			return false;
		if(!Graphics.tactileAMT&&!trackWithoutCollisions)
			return false;

		List<SourceData> sources = new ArrayList<>();
		List<AMTModelHeader> headers = new ArrayList<>();

		for(Entry<String, ResLoc> entry : aabbLocations.entrySet())
		{
			ResLoc loc = entry.getValue();
			if(loc==null)
				continue;

			SourceData data = loadSource(loc);
			if(data!=null)
			{
				sources.add(data);
				headers.add(data.header);
			}
		}

		if(sources.isEmpty())
			return false;

		AMTModelHeader mergedHeader = headers.size()==1?headers.get(0): new AMTModelHeader(headers.toArray(new AMTModelHeader[0]));

		List<EntityAMTTactile> addedAll = new ArrayList<>();
		for(SourceData data : sources)
		{
			TactileTransform transform = TactileTransform.resolve(data.transforms, getFacing(), getIsMirrored());
			ArrayList<EntityAMTTactile> tempEntities = parseTactiles(data.tactile, data.allBounds, mergedHeader, transform);
			addedAll.addAll(processTactiles(tempEntities, mergedHeader, transform));
		}

		mergedHeader.applyHierarchy(addedAll);
		entitiesByName.clear();
		entities.forEach(e -> entitiesByName.put(e.name, e));
		managedEntities.clear();
		managedEntities.addAll(entities);
		partArray = entities.toArray(new EntityAMTTactile[0]);

		//Spawn packets must contain the final model-space position. Spawning at the master
		//block first leaves clients colliding with stale boxes until the tracker sends a move.
		entities.forEach(EntityAMTTactile::defaultizeAnimation);
		applyAnimationPositions(true);
		if(Graphics.tactileAMT)
		{
			addedAll.forEach(getWorld()::spawnEntity);
			synchronizeEntities();
		}

		return true;
	}

	@Nullable
	private SourceData loadSource(ResLoc sourceLoc)
	{
		SourceData cached = SOURCE_CACHE.get(sourceLoc);
		if(cached!=null)
			return cached;

		//Load the header json
		JsonObject jsonObject = AMTLoader.readServerFileToJson(sourceLoc, "animation");
		if(jsonObject.size()==0)
			return null;

		//Collect AABB dictionary
		Map<String, AxisAlignedBB> allBounds = (!jsonObject.has("bounds")?Collections.<Entry<String, JsonElement>>emptySet():
				jsonObject.get("bounds").getAsJsonObject().entrySet())
				.stream()
				.filter(e -> e.getValue() instanceof JsonArray)
				.map(e -> {
					JsonArray array = e.getValue().getAsJsonArray();
					return new Tuple<>(e.getKey(), getRawAxisAlignedBB(array));
				})
				.collect(Collectors.toMap(Tuple::getFirst, Tuple::getSecond));

		if(!jsonObject.has("tactile"))
			return null;

		JsonObject transforms = jsonObject.has("tactile_transforms")&&jsonObject.get("tactile_transforms").isJsonObject()?
				jsonObject.getAsJsonObject("tactile_transforms"): null;

		JsonObject tactile = jsonObject.get("tactile").getAsJsonObject();

		//Read header
		ResLoc headerLoc = null;
		if(tactile.has("_schema"))
			headerLoc = ResLoc.of(new ResourceLocation(tactile.get("_schema").getAsString()));

		//Header absent, can't continue loading
		if(headerLoc==null)
			return null;

		AMTModelHeader header = HEADERS.computeIfAbsent(headerLoc, AMTLoader::loadHeaderServer);
		SourceData data = new SourceData(header, tactile, allBounds, transforms);
		SOURCE_CACHE.put(sourceLoc, data);
		return data;
	}

	private static class SourceData
	{
		private final AMTModelHeader header;
		private final JsonObject tactile;
		private final Map<String, AxisAlignedBB> allBounds;
		@Nullable
		private final JsonObject transforms;

		private SourceData(AMTModelHeader header, JsonObject tactile, Map<String, AxisAlignedBB> allBounds,
						   @Nullable JsonObject transforms)
		{
			this.header = header;
			this.tactile = tactile;
			this.allBounds = allBounds;
			this.transforms = transforms;
		}
	}

	@Nonnull
	private ArrayList<EntityAMTTactile> parseTactiles(JsonObject tactile, Map<String, AxisAlignedBB> allBounds,
													  AMTModelHeader header, TactileTransform transform)
	{
		//Load entities
		ArrayList<EntityAMTTactile> tempEntities = new ArrayList<>();
		for(Entry<String, JsonElement> entries : tactile.entrySet())
		{
			//AABB entry tree
			if(entries.getValue().isJsonArray())
			{
				//AABB entries
				JsonArray array = entries.getValue().getAsJsonArray();
				for(JsonElement box : array)
				{
					//Accept only objects
					if(!box.isJsonObject())
						continue;
					JsonObject boxObject = box.getAsJsonObject();

					//Default values
					Vec3d offset = Vec3d.ZERO;
					AxisAlignedBB aabb = new AxisAlignedBB(-0.5, -0.5, -0.5, 0.5, 0.5, 0.5);

					//Additional Offset
					if(boxObject.has("offset"))
					{
						JsonArray offsetArray = boxObject.get("offset").getAsJsonArray();
						offset = new Vec3d(
								offsetArray.get(0).getAsDouble(),
								offsetArray.get(1).getAsDouble(),
								offsetArray.get(2).getAsDouble()
						).scale(0.0625);
					}

					//Repeated objects may use templates
					if(boxObject.has("type"))
						aabb = allBounds.getOrDefault(boxObject.get("type").getAsString(), aabb);
					else if(boxObject.has("bounds"))
						aabb = getRawAxisAlignedBB(boxObject.get("bounds").getAsJsonArray());

					//Add entity to the list and create it in the world
					EntityAMTTactile entity = new EntityAMTTactile(this, entries.getKey(),
							processOffset(header, transform, entries.getKey(), offset), transform.transformBounds(aabb));
					entityTransforms.put(entity, transform);
					tempEntities.add(entity);

				}
			}
		}
		return tempEntities;
	}

	private Vec3d processOffset(AMTModelHeader header, TactileTransform transform, String key, Vec3d offset)
	{
		return transform.transformPosition(header.getOffset(key).add(offset));
	}

	/**
	 * Detect if a there are multiple objects of the same name
	 * If yes -> create a Main Object to optimize the structure/animation and add all objects of the same name as its children, then rename them to OBJ_child[number]
	 * If no -> the object is a Main Object, it will be a part of animation
	 * In both cases, the Main Object may have a parent, which it will base its position on
	 **/
	private List<EntityAMTTactile> processTactiles(ArrayList<EntityAMTTactile> tempEntities,
												   AMTModelHeader header, TactileTransform transform)
	{
		List<EntityAMTTactile> added = new ArrayList<>();
		Map<String, List<EntityAMTTactile>> grouped = tempEntities.stream()
				.collect(Collectors.groupingBy(e -> e.name, LinkedHashMap::new, Collectors.toList()));
		for(Entry<String, List<EntityAMTTactile>> entry : grouped.entrySet())
		{
			List<EntityAMTTactile> matching = entry.getValue();

			if(matching.size()==1)
			{
				EntityAMTTactile amt = matching.get(0);
				entities.add(amt);
				added.add(amt);
			}
			else
			{
				//Add parent entity with empty AABB
				EntityAMTTactile parent = new EntityAMTTactile(this, entry.getKey(),
						processOffset(header, transform, entry.getKey(), Vec3d.ZERO),
						new AxisAlignedBB(0, 0, 0, 0, 0, 0));
				entityTransforms.put(parent, transform);
				entities.add(parent);
				added.add(parent);

				//Rename child objects to OBJ_child[n]
				for(int i = 0; i < matching.size(); i++)
				{
					matching.get(i).name += "_child"+i;
					matching.get(i).setParent(parent);
					added.add(matching.get(i));
				}
				entities.addAll(matching);
			}
		}
		return added;
	}

	@Nonnull
	private static AxisAlignedBB getRawAxisAlignedBB(JsonArray array)
	{
		return new AxisAlignedBB(
				array.get(0).getAsDouble()*0.0625,
				array.get(1).getAsDouble()*0.0625,
				array.get(2).getAsDouble()*0.0625,
				array.get(3).getAsDouble()*0.0625,
				array.get(4).getAsDouble()*0.0625,
				array.get(5).getAsDouble()*0.0625
		);
	}

	//--- Called by Listener ---//

	/**
	 * Resets all the Tactiles to their default position.<br>
	 * Can be called instead of {@link #update(ResLoc, float)}
	 */
	public void defaultize()
	{
		//Must be initialized before applying animation
		if(worldSupplier.get().isRemote)
			return;
		if(!initialized)
			initialized = init();
		if(!initialized)
			return;

		entities.forEach(EntityAMTTactile::defaultizeAnimation);
		applyAnimationPositions();
	}

	/**
	 * @param animation resource location of the animation
	 * @param time      time 0-1 of this animation
	 */
	public void update(@Nullable ResLoc animation, float time)
	{
		if(worldSupplier.get().isRemote)
			return;
		//Must be initialized before applying animation
		if(!initialized&&!(initialized = init()))
			return;

		if(animation==null)
		{
			applyAnimationPositions();
			return;
		}

		applyAnimation(animation, time);
		applyAnimationPositions();
	}

	/**
	 * Applies a complete animation set from the default pose, then recalculates the hierarchy once.
	 *
	 * @param animationLocations animation resource locations; entries may be null
	 * @param animationTimes     matching animation progress values
	 */
	public void update(@Nonnull ResLoc[] animationLocations, @Nonnull float[] animationTimes)
	{
		if(worldSupplier.get().isRemote)
			return;
		if(animationLocations.length!=animationTimes.length)
			throw new IllegalArgumentException("Animation and time arrays must have equal lengths");
		if(!initialized&&!(initialized = init()))
			return;

		entities.forEach(EntityAMTTactile::defaultizeAnimation);
		for(int i = 0; i < animationLocations.length; i++)
			applyAnimation(animationLocations[i], animationTimes[i]);
		applyAnimationPositions();
	}

	private void applyAnimation(@Nullable ResLoc animation, float time)
	{
		if(animation==null)
			return;
		IIAnimationCollisionMap mapped = animations.computeIfAbsent(animation, this::loadAnimation);
		if(mapped!=null)
			mapped.apply(time);
	}

	private void applyAnimationPositions()
	{
		applyAnimationPositions(false);
	}

	private void applyAnimationPositions(boolean snapToPosition)
	{
		BlockPos handlerPos = getPos();
		Set<EntityAMTTactile> applied = new HashSet<>();
		for(EntityAMTTactile e : entities)
			applyEntityTransformRecursive(e, handlerPos, applied, snapToPosition);
	}

	private void applyEntityTransformRecursive(EntityAMTTactile e, BlockPos handlerPos,
											   Set<EntityAMTTactile> applied, boolean snapToPosition)
	{
		if(applied.contains(e))
			return;

		EntityAMTTactile parent = e.getParent();
		if(parent!=null)
			applyEntityTransformRecursive(parent, handlerPos, applied, snapToPosition);

		e.prevPosX = e.posX;
		e.prevPosY = e.posY;
		e.prevPosZ = e.posZ;

		if(parent==null)
		{
			e.posX = handlerPos.getX()+e.offset.x+e.translation.x;
			e.posY = handlerPos.getY()+e.offset.y+e.translation.y;
			e.posZ = handlerPos.getZ()+e.offset.z+e.translation.z;
			e.rotationPitch = (float)e.rotation.x;
			e.rotationYaw = (float)e.rotation.y;
			e.setRotationRoll((float)e.rotation.z);
		}
		else
		{
			Vec3d relativeOffset = e.offset.subtract(parent.offset);
			e.rotationYaw = (float)(parent.rotationYaw+e.rotation.y);
			e.rotationPitch = (float)(parent.rotationPitch+e.rotation.x);
			e.setRotationRoll((float)(parent.getRotationRoll()+e.rotation.z));

			//A part's own rotation changes its orientation and descendants, not its pivot position.
			Vec3d angle = new Matrix4().setIdentity()
					.rotate(Math.toRadians(parent.rotationYaw), 0, -1, 0)
					.rotate(Math.toRadians(parent.getRotationRoll()), 0, 0, -1)
					.rotate(Math.toRadians(parent.rotationPitch), -1, 0, 0)
					.apply(relativeOffset.add(e.translation));

			e.posX = parent.posX+angle.x;
			e.posY = parent.posY+angle.y;
			e.posZ = parent.posZ+angle.z;
		}

		if(snapToPosition)
		{
			e.prevPosX = e.lastTickPosX = e.posX;
			e.prevPosY = e.lastTickPosY = e.posY;
			e.prevPosZ = e.lastTickPosZ = e.posZ;
			e.prevRotationYaw = e.rotationYaw;
			e.prevRotationPitch = e.rotationPitch;
			e.motionX = e.motionY = e.motionZ = 0;
		}
		else
		{
			e.motionX = e.posX-e.prevPosX;
			e.motionY = e.posY-e.prevPosY;
			e.motionZ = e.posZ-e.prevPosZ;
		}

		applied.add(e);
	}

	/**
	 * Loads an AMT animation on server side and maps it for this handler's Tactiles.
	 *
	 * @param res animation to be loaded
	 * @return a mapped animation
	 */
	private IIAnimationCollisionMap loadAnimation(ResLoc res)
	{
		IIAnimation anim = ANIMATIONS.computeIfAbsent(res, AMTLoader::loadAnimationServer);

		//Attempt mapping and caching the animation
		IIAnimationCollisionMap mapped = null;
		if(anim!=null)
			mapped = IIAnimationCollisionMap.create(entities, anim, entityTransforms);

		//Whether loaded or not, return it
		return mapped;
	}

	/**
	 * Reloads all properties of this Tactile Handler.<br>
	 * Called during multiblock reload.
	 */
	public void forceReload()
	{
		resetEntities();
		SOURCE_CACHE.clear();
		HEADERS.clear();
		ANIMATIONS.clear();
	}

	/**
	 * Sends a complete snapshot after the entity model has been rebuilt.
	 */
	public void synchronizeEntities()
	{
		if(!getWorld().isRemote)
			entities.forEach(EntityAMTTactile::synchronize);
	}

	/**
	 * Removes this manager's entities and clears its animation state.
	 */
	public void resetEntities()
	{
		this.initialized = false;
		this.entities.forEach(Entity::setDead);
		this.entities.clear();
		this.managedEntities.clear();
		this.entitiesByName.clear();
		this.entityTransforms.clear();
		this.partArray = new EntityAMTTactile[0];
		this.animations.clear();
		if(this.livingEntity!=null)
			this.livingEntity.setDead();
		this.livingEntity = null;
	}

	//--- Tactile Handling ---//

	/**
	 * @return the world the Tactiles are in
	 */
	public World getWorld()
	{
		return worldSupplier.get();
	}

	/**
	 * Will recalculate the positions if the {@link ITactileListener} moved (for some reason)
	 *
	 * @return listener's position
	 */
	public BlockPos getPos()
	{
		return posSupplier.get();
	}

	public EnumFacing getFacing()
	{
		return facingSupplier.get();
	}

	public boolean getIsMirrored()
	{
		return mirroredSupplier!=null&&mirroredSupplier.get();
	}

	/**
	 * Called when a Tactile is attacked
	 *
	 * @param tactile attacked Tactile
	 * @param source  damage source
	 * @param amount  amount of damage dealt
	 */
	public boolean onAttacked(EntityAMTTactile tactile, DamageSource source, float amount)
	{
		return listener.onTactileDamage(tactile, source, amount);
	}

	/**
	 * Called when a player right-clicks a Tactile
	 *
	 * @param tactile tactile clicked
	 * @param player  player that clicked
	 * @param hand    player's hand
	 * @return whether interaction was successful
	 */
	public boolean onInteract(EntityAMTTactile tactile, EntityPlayer player, EnumHand hand)
	{
		return listener.onTactileInteract(tactile, player, hand);
	}

	public boolean onCollide(EntityAMTTactile tactile, Entity entity)
	{
		return listener.onTactileCollide(tactile, entity);
	}

	public ArrayList<EntityAMTTactile> getEntities()
	{
		return entities;
	}

	/**
	 * Gets a tactile by its final AMT part name.
	 */
	@Nullable
	public EntityAMTTactile getPart(String partName)
	{
		ensureInitialized();
		return partName==null?null: entitiesByName.get(partName);
	}

	/**
	 * Gets a tactile's current world position, or the zero vector when it is unavailable.
	 */
	@Nonnull
	public Vec3d getPosition(String partName)
	{
		EntityAMTTactile part = getPart(partName);
		return part==null?Vec3d.ZERO: part.getPositionVector();
	}

	/**
	 * Gets a tactile's current yaw and pitch, or zero rotation when it is unavailable.
	 */
	@Nonnull
	public float[] getRotation(String partName)
	{
		EntityAMTTactile part = getPart(partName);
		return part==null?new float[]{0, 0}: new float[]{part.rotationYaw, part.rotationPitch};
	}

	/**
	 * Creates the invisible living multipart root used for ownership and projectile attribution.
	 */
	@Nonnull
	public EntityTactileLivingBase getOrCreateLivingEntity(@Nullable OwnerIdentity owner, @Nullable String customName)
	{
		ensureInitialized();
		if(livingEntity==null||livingEntity.isDead)
		{
			livingEntity = new EntityTactileLivingBase(this);
			livingEntity.setOwnerIdentity(owner);
			livingEntity.setTactileName(customName);
			Vec3d position = getLivingEntityPosition();
			livingEntity.setPosition(position.x, position.y, position.z);
			getWorld().spawnEntity(livingEntity);
		}
		else
		{
			livingEntity.setOwnerIdentity(owner);
			livingEntity.setTactileName(customName);
		}
		return livingEntity;
	}

	public void setLivingEntityPosition(@Nullable Vec3d position)
	{
		this.livingEntityPosition = position;
		if(livingEntity!=null&&!livingEntity.isDead)
		{
			Vec3d current = getLivingEntityPosition();
			livingEntity.setPosition(current.x, current.y, current.z);
		}
	}

	Vec3d getLivingEntityPosition()
	{
		return livingEntityPosition==null?new Vec3d(getPos()).addVector(0.5, 0.5, 0.5): livingEntityPosition;
	}

	private void ensureInitialized()
	{
		if(!initialized&&worldSupplier.get()!=null&&!worldSupplier.get().isRemote)
			initialized = init();
	}

	EntityAMTTactile[] getPartArray()
	{
		return partArray;
	}

	boolean owns(EntityAMTTactile tactile)
	{
		return managedEntities.contains(tactile);
	}

	boolean owns(EntityTactileLivingBase entity)
	{
		return livingEntity==entity;
	}

	boolean isManagedEntity(Entity entity)
	{
		return entity==livingEntity||entity instanceof EntityAMTTactile&&owns((EntityAMTTactile)entity);
	}

	/**
	 * Listener class for Tactile events
	 *
	 * @author Pabilo8 (pabilo@iiteam.net)
	 * @since 11.10.2023
	 */
	public interface ITactileListener
	{
		/**
		 * @return tactile handler instance this listener is using
		 */
		@Nullable
		TactileManager getTactileHandler();

		/**
		 * @return true if interaction happened
		 */
		default boolean onTactileInteract(EntityAMTTactile tactile, EntityPlayer player, EnumHand hand)
		{
			return false;
		}

		/**
		 * @return true if damage had effect
		 */
		default boolean onTactileDamage(EntityAMTTactile tactile, DamageSource source, float amount)
		{
			return false;
		}

		/**
		 * @return true if interaction happened
		 */
		default boolean onTactileCollide(EntityAMTTactile tactile, Entity entity)
		{
			return false;
		}
	}

}
