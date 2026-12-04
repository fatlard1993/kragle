package justfatlard.kragle;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Which blocks have been glued, and by whom: single blocks a bottle glued, and whole areas
 * {@code /kragle} glued.
 *
 * <p>Kept here rather than on the block, because a block has nowhere to keep it: the glue is on
 * any block at all, including the ones that are only a state and carry nothing of their own.
 * Per world, because a position means nothing without one.
 *
 * <p>An area is kept as its box, not as the blocks in it: a few chunks to bedrock are millions of
 * blocks. So an area glues places rather than blocks, and a block built in one later is glued too.
 * Nothing is glued twice: gluing an area takes over the single blocks and older areas inside it, so
 * any position has one glue or none.
 */
public final class KragleMarks extends SavedData {
	private static final String STORAGE_KEY = "kragle_marks";

	private record Mark(long pos, Glue glue) {
		static final Codec<Mark> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.LONG.fieldOf("pos").forGetter(Mark::pos),
			Glue.FIELDS.forGetter(Mark::glue)
		).apply(instance, Mark::new));
	}

	/** An area glued whole. */
	public record Area(Box box, Glue glue) {
		static final Codec<Area> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Box.CODEC.fieldOf("box").forGetter(Area::box),
			Glue.FIELDS.forGetter(Area::glue)
		).apply(instance, Area::new));
	}

	private record Data(List<Mark> marks, List<Area> areas) {
		static final Codec<Data> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Mark.CODEC.listOf().optionalFieldOf("marks", List.of()).forGetter(Data::marks),
			Area.CODEC.listOf().optionalFieldOf("areas", List.of()).forGetter(Data::areas)
		).apply(instance, Data::new));
	}

	/** What one change to an area undid or took over: single blocks, and areas cut or swallowed. */
	public record Changed(int blocks, int areas) {}

	public static final Codec<KragleMarks> CODEC = Data.CODEC.xmap(KragleMarks::fromData, KragleMarks::toData);
	private static final SavedDataType<KragleMarks> TYPE = new SavedDataType<>(
		Identifier.parse(STORAGE_KEY), KragleMarks::new, CODEC, DataFixTypes.LEVEL);

	private final Map<Long, Glue> glued = new HashMap<>();
	private final List<Area> areas = new ArrayList<>();

	public static KragleMarks get(ServerLevel level) {
		return level.getDataStorage().computeIfAbsent(TYPE);
	}

	private static KragleMarks fromData(Data data) {
		KragleMarks marks = new KragleMarks();
		for (Mark mark : data.marks()) marks.glued.put(mark.pos(), mark.glue());
		marks.areas.addAll(data.areas());
		return marks;
	}

	private Data toData() {
		List<Mark> out = new ArrayList<>();
		for (Map.Entry<Long, Glue> entry : this.glued.entrySet()) out.add(new Mark(entry.getKey(), entry.getValue()));
		return new Data(out, List.copyOf(this.areas));
	}

	/** Whose glue holds this block, or null for a block nobody has. */
	public Glue ownerOf(BlockPos pos) {
		Glue single = this.glued.get(pos.asLong());
		if (single != null) return single;
		Area area = areaAt(pos);
		return area == null ? null : area.glue();
	}

	/** The glued area this block is in, or null. */
	public Area areaAt(BlockPos pos) {
		for (Area area : this.areas) if (area.box().contains(pos)) return area;
		return null;
	}

	public boolean isGlued(BlockPos pos) {
		return ownerOf(pos) != null;
	}

	public void glue(BlockPos pos, Glue glue) {
		this.glued.put(pos.asLong(), glue);
		this.setDirty();
	}

	public void glue(BlockPos pos, UUID owner, String ownerName) {
		glue(pos, Glue.of(owner, ownerName));
	}

	/** Forget a single block: it was unglued, or it is gone and the glue went with it. An area stays. */
	public boolean forget(BlockPos pos) {
		boolean had = this.glued.remove(pos.asLong()) != null;
		if (had) this.setDirty();
		return had;
	}

	/** Glue every place in the box for these owners, taking over whatever glue was there before. */
	public Changed glueArea(Box box, Glue glue) {
		Changed taken = unglueArea(box);
		this.areas.add(new Area(box, glue));
		this.setDirty();
		return taken;
	}

	/** Take the glue off every place in the box: single blocks in it, and the parts of areas in it. */
	public Changed unglueArea(Box box) {
		int blocks = 0;
		var singles = this.glued.keySet().iterator();
		while (singles.hasNext()) {
			if (box.contains(BlockPos.of(singles.next()))) {
				singles.remove();
				blocks++;
			}
		}
		int cut = 0;
		List<Area> kept = new ArrayList<>(this.areas.size());
		for (Area area : this.areas) {
			if (!area.box().intersects(box)) {
				kept.add(area);
				continue;
			}
			cut++;
			for (Box rest : area.box().minus(box)) kept.add(new Area(rest, area.glue()));
		}
		this.areas.clear();
		this.areas.addAll(kept);
		if (blocks > 0 || cut > 0) this.setDirty();
		return new Changed(blocks, cut);
	}

	public List<Area> areas() {
		return List.copyOf(this.areas);
	}

	public int count() {
		return this.glued.size() + this.areas.size();
	}
}
