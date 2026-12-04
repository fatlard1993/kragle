package justfatlard.kragle;

import java.util.ArrayList;
import java.util.List;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Util;

/** A box of blocks, edges included. Immutable, unlike the game's own {@code BoundingBox}. */
public record Box(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
	public Box {
		if (minX > maxX || minY > maxY || minZ > maxZ) throw new IllegalArgumentException("inside-out box");
	}

	public static Box corners(BlockPos a, BlockPos b) {
		return new Box(Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ()),
			Math.max(a.getX(), b.getX()), Math.max(a.getY(), b.getY()), Math.max(a.getZ(), b.getZ()));
	}

	public boolean contains(int x, int y, int z) {
		return x >= minX && x <= maxX && y >= minY && y <= maxY && z >= minZ && z <= maxZ;
	}

	public boolean contains(BlockPos pos) {
		return contains(pos.getX(), pos.getY(), pos.getZ());
	}

	public boolean intersects(Box other) {
		return minX <= other.maxX && maxX >= other.minX && minY <= other.maxY && maxY >= other.minY
			&& minZ <= other.maxZ && maxZ >= other.minZ;
	}

	public long volume() {
		return (long) (maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1);
	}

	/**
	 * What is left of this box with {@code cut} taken out: none, this box whole, or up to six boxes that
	 * cover the rest without overlapping. Slabs below and above the cut first, then the sides of the
	 * layer the cut passes through.
	 */
	public List<Box> minus(Box cut) {
		if (!intersects(cut)) return List.of(this);
		List<Box> left = new ArrayList<>(6);
		int y0 = Math.max(minY, cut.minY), y1 = Math.min(maxY, cut.maxY);
		if (minY < y0) left.add(new Box(minX, minY, minZ, maxX, y0 - 1, maxZ));
		if (maxY > y1) left.add(new Box(minX, y1 + 1, minZ, maxX, maxY, maxZ));
		int x0 = Math.max(minX, cut.minX), x1 = Math.min(maxX, cut.maxX);
		if (minX < x0) left.add(new Box(minX, y0, minZ, x0 - 1, y1, maxZ));
		if (maxX > x1) left.add(new Box(x1 + 1, y0, minZ, maxX, y1, maxZ));
		int z0 = Math.max(minZ, cut.minZ), z1 = Math.min(maxZ, cut.maxZ);
		if (minZ < z0) left.add(new Box(x0, y0, minZ, x1, y1, z0 - 1));
		if (maxZ > z1) left.add(new Box(x0, y0, z1 + 1, x1, y1, maxZ));
		return left;
	}

	public static final Codec<Box> CODEC = Codec.INT_STREAM.comapFlatMap(
		stream -> Util.fixedSize(stream, 6).map(v -> new Box(v[0], v[1], v[2], v[3], v[4], v[5])),
		box -> java.util.stream.IntStream.of(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ));
}
