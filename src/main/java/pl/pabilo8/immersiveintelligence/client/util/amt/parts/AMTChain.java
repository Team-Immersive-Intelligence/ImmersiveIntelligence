package pl.pabilo8.immersiveintelligence.client.util.amt.parts;

import blusunrize.immersiveengineering.api.energy.wires.ImmersiveNetHandler.Connection;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing.AxisDirection;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec2f;
import net.minecraft.util.math.Vec3d;
import pl.pabilo8.immersiveintelligence.api.rotary.belt.MotorBeltType;
import pl.pabilo8.immersiveintelligence.client.IIClientUtils;
import pl.pabilo8.immersiveintelligence.client.render.mechanical_device.BeltModelStorage;
import pl.pabilo8.immersiveintelligence.client.util.amt.AMTLoader;
import pl.pabilo8.immersiveintelligence.client.util.amt.AMTUtils;
import pl.pabilo8.immersiveintelligence.client.util.amt.models.AMTModel;
import pl.pabilo8.immersiveintelligence.common.block.rotary_device.tileentity.TileEntityMechanicalConnectable;
import pl.pabilo8.immersiveintelligence.common.util.IIMath;
import pl.pabilo8.immersiveintelligence.common.util.ResLoc;
import pl.pabilo8.immersiveintelligence.common.util.amt.AMTModelHeader;
import pl.pabilo8.immersiveintelligence.common.util.amt.IIAnimation;
import pl.pabilo8.immersiveintelligence.common.util.amt.IIAnimation.IIAnimationGroup;
import pl.pabilo8.immersiveintelligence.common.util.amt.IIAnimation.IIVectorLine;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.EasyNBT;

import javax.annotation.Nonnull;
import java.util.ArrayList;

/**
 * AMT type for drawing chains
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 02.08.2024
 */
public class AMTChain extends AMT
{
	//--- Path Data ---//
	private final ArrayList<Vec3d> nodes = new ArrayList<>();
	private AMTQuads segment;
	private IIVectorLine animPosition, animRotation;
	private float segmentLength, segmentOffset;
	private int segments;

	//--- Compiled Path ---//
	private boolean compiled;

	public AMTChain(String name, Vec3d originPos)
	{
		super(name, originPos);
	}

	public AMTChain(String name, AMTModelHeader header)
	{
		this(name, header.getOffset(name));
	}

	//--- Belt Path ---//

	public static AMTChain getChainForNetwork(TileEntityMechanicalConnectable startTE, Connection connection)
	{
		//Connection length
		Vec3d pointEnd = new Vec3d(connection.end).subtract(new Vec3d(connection.start));
		//Belts can be connected only on X or Z axis
		boolean mainAxisIsX = pointEnd.z==0, negative = false;
		TileEntityMechanicalConnectable endTE = (TileEntityMechanicalConnectable)startTE.getWorld().getTileEntity(connection.end);
		Vec2f end = new Vec2f(-(float)(mainAxisIsX?pointEnd.x: pointEnd.z), (float)pointEnd.y);
		assert endTE!=null;
		float angle = (float)((Math.atan2(end.x, end.y)*(180/Math.PI))-90);

		//Orient the belt plane
		if(connection.vertical)
			angle += 180;
		else if(startTE.getFacing().getAxisDirection()==AxisDirection.NEGATIVE^mainAxisIsX)
		{
			end = new Vec2f(-end.x, end.y);
			angle += 180;
		}
		else
			angle = -angle;

		assert connection.cableType instanceof MotorBeltType;
		AMTChain chain = new AMTChain("chain", Vec3d.ZERO)
				.withSegmentModel(BeltModelStorage.getModelForBelt(((MotorBeltType)connection.cableType)));

		//First half of the start connector arc
		for(float i = 0; i <= 90; i += 45)
		{
			Vec2f offset = new Vec2f(
					(float)(Math.cos(Math.toRadians(angle+i+180))*(startTE.getRadius()+1)/16d),
					(float)(Math.sin(Math.toRadians(angle+i+180))*(startTE.getRadius()+1)/16d)
			);
			chain.withNode(offset.x, offset.y, angle+i+90);
		}

		//End connector arc
		for(float i = 90; i <= 270; i += 45)
		{
			Vec2f offset = new Vec2f(
					(float)(Math.cos(Math.toRadians(angle+i-180))*(endTE.getRadius()+1)/16d)+end.x,
					(float)(Math.sin(Math.toRadians(angle+i-180))*(endTE.getRadius()+1)/16d)+end.y
			);
			chain.withNode(offset.x, offset.y, angle+i+90);
		}

		//Second half of the start connector arc
		for(float i = 270; i <= 360; i += 45)
		{
			Vec2f offset = new Vec2f(
					(float)(Math.cos(Math.toRadians(angle+i+180))*(startTE.getRadius()+1)/16d),
					(float)(Math.sin(Math.toRadians(angle+i+180))*(startTE.getRadius()+1)/16d)
			);
			chain.withNode(offset.x, offset.y, angle+i+90);
		}

		return chain;
	}

	//--- Builder ---//

	public AMTChain withSegmentModel(AMTQuads segment)
	{
		this.segment = new AMTQuads("nucular_chargis", segment.originPos, segment.quads);
//		this.segment = segment;

		//Measure the segment along X
		float minX = Float.MAX_VALUE, maxX = -Float.MAX_VALUE;
		for(BakedQuad quad : segment.quads)
			for(Vec3d vertex : IIClientUtils.extractVertexPositions(quad))
			{
				if(vertex.x < minX)
					minX = (float)vertex.x;
				if(vertex.x > maxX)
					maxX = (float)vertex.x;
			}
		segmentLength = maxX-minX;

		disposeOf();
		return this;
	}

	public AMTChain clearNodes()
	{
		nodes.clear();
		disposeOf();
		return this;
	}

	public AMTChain withNode(double x, double y, double dir)
	{
		nodes.add(new Vec3d(x, y, dir));
		disposeOf();
		return this;
	}

	public AMTChain withNodesFromAnimation(ResLoc animationLoc)
	{
		IIAnimation animation = AMTLoader.loadAnimation(animationLoc);
		IIAnimationGroup leadingGroup = animation.getLeadingGroup();
		IIVectorLine positions = leadingGroup.position;
		IIVectorLine rotations = leadingGroup.rotation;
		if(positions!=null&&rotations!=null)
		{
			int iterations = Math.min(positions.values.length, rotations.values.length)-1;
			for(int i = 0; i < positions.values.length; i++)
				withNode(positions.values[i].z, positions.values[i].y, 180-rotations.values[Math.min(iterations, i)].x);
		}

		return this;
	}

	//--- Properties ---//

	@Override
	public void applyProperties(EasyNBT nbt)
	{
		super.applyProperties(nbt);
		nbt.checkSetString("segment_model", model -> {
			AMT part = new AMTModel(DefaultVertexFormats.BLOCK, ResLoc.of(model)).batch("segment");
			if(part instanceof AMTQuads)
				withSegmentModel((AMTQuads)part);
		});
		if(nbt.hasKey("nodes"))
		{
			clearNodes();
			//Convert path nodes from model pixels
			nbt.streamList(NBTTagCompound.class, "nodes").forEach(node ->
					withNode(node.getDouble("x")/16d, node.getDouble("y")/16d, node.getDouble("angle")));
		}
	}

	public void setProgress(float progress)
	{
		setProperty(progress);
	}

	//--- Rendering ---//

	@Override
	protected void draw(Tessellator tes, BufferBuilder buf)
	{
		if(!compiled)
		{
			if(segment==null||segmentLength <= 0||nodes.size() < 2)
				return;

			//Measure the path
			float totalDistance = 0;
			int size = nodes.size();

			Vec3d[] positions = new Vec3d[size+1];
			Vec3d[] rotations = new Vec3d[size+1];
			float[] times = new float[size+1];

			//Build the animation path
			for(int n = 0; n < size; n++)
			{
				Vec3d thisNode = nodes.get(n);
				Vec3d nextNode = nodes.get((int)IIMath.positiveModulo(n-1, nodes.size()));

				times[n] = (float)Math.sqrt(Math.pow(nextNode.x-thisNode.x, 2)+Math.pow(nextNode.y-thisNode.y, 2));
				positions[n] = new Vec3d(thisNode.x, thisNode.y, 0);
				rotations[n] = new Vec3d(0, 0, thisNode.z);
				totalDistance += times[n];
				times[n] = totalDistance;
			}

			positions[size] = positions[0];
			rotations[size] = rotations[0].scale(-1);
			times[size] = 1;

			if(totalDistance!=0)
				for(int i = size-1; i >= 0; i--)
					times[i] = (times[i]-times[0])/totalDistance;

			animPosition = new IIVectorLine(times, positions);
			animRotation = new IIVectorLine(times, rotations);
			segments = MathHelper.floor(totalDistance/segmentLength);
			segmentOffset = 1f/segments;

			compiled = true;
		}
		else
		{
			GlStateManager.translate(0.5, 0.5, 0.5);
			//Draw belt segments
			for(int i = 0; i < segments; i++)
			{
				Vec3d translate = animPosition.getForTime((property+(i*segmentOffset))%1f);
				Vec3d rotate = animRotation.getForTime((property+(i*segmentOffset))%1f);

				GlStateManager.pushMatrix();
				GlStateManager.translate(translate.x, translate.y, translate.z);
				GlStateManager.rotate((float)rotate.z, 0, 0, 1);

				segment.draw(tes, buf);
				GlStateManager.popMatrix();
			}
			/*for(Vec3d value : animPosition.values)
			{
				GlStateManager.pushMatrix();
				GlStateManager.translate(value.x, value.y, value.z);

				segment.draw(tes, buf);
				GlStateManager.popMatrix();
			}*/
		}
	}

	@Override
	@Nonnull
	public AxisAlignedBB getBoundingBox()
	{
		if(nodes.isEmpty())
			return new AxisAlignedBB(originPos, originPos);
		Vec3d first = nodes.get(0);
		AxisAlignedBB aabb = new AxisAlignedBB(first, first);
		for(Vec3d node : nodes)
			aabb.union(new AxisAlignedBB(
					node.subtract(segmentLength/2, segmentLength/2, segmentLength/2),
					node.addVector(segmentLength/2, segmentLength/2, segmentLength/2)
			));
		return aabb;
	}

	//--- Lifecycle ---//

	@Override
	protected AMT renamedCopy(String newName)
	{
		AMTChain clone = new AMTChain(newName, originPos);
		clone.nodes.addAll(nodes);
		clone.segment = segment;
		return clone;
	}

	@Override
	public void disposeOf()
	{
		AMTUtils.disposeOf(segment);
		compiled = false;
	}
}
