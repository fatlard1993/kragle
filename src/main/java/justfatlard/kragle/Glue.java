package justfatlard.kragle;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;

/**
 * Whose glue it is: one player, or several, any of whom may take apart what it holds.
 *
 * <p>A bottle glues for whoever used it; {@code /kragle} on an area glues for the players it names.
 * Each owner keeps the name they had, because somebody has to be told who to ask.
 */
public record Glue(List<Owner> owners) {
	public record Owner(UUID id, String name) {}

	public Glue {
		if (owners.isEmpty()) throw new IllegalArgumentException("glue with no owner");
		owners = List.copyOf(owners);
	}

	public static Glue of(UUID id, String name) {
		return new Glue(List.of(new Owner(id, name)));
	}

	public boolean has(UUID id) {
		for (Owner owner : this.owners) if (owner.id().equals(id)) return true;
		return false;
	}

	/** Whether the same players hold both, whatever names each was saved with and in whatever order. */
	public boolean sameOwners(Glue other) {
		if (other == null || other.owners.size() != this.owners.size()) return false;
		for (Owner owner : other.owners) if (!has(owner.id())) return false;
		return true;
	}

	/** "Ann", "Ann and Bo", "Ann, Bo and Cy". */
	public String names() {
		List<String> names = this.owners.stream().map(Owner::name).toList();
		if (names.size() == 1) return names.getFirst();
		return String.join(", ", names.subList(0, names.size() - 1)) + " and " + names.getLast();
	}

	private static final Codec<Owner> OWNER_CODEC = RecordCodecBuilder.create(instance -> instance.group(
		UUIDUtil.CODEC.fieldOf("owner").forGetter(Owner::id),
		Codec.STRING.optionalFieldOf("ownerName", "").forGetter(Owner::name)
	).apply(instance, Owner::new));

	/**
	 * The first owner in the fields a glue has always been saved in, so glue saved before there could
	 * be several reads back as it was; anyone after the first is in {@code others}.
	 */
	public static final MapCodec<Glue> FIELDS = RecordCodecBuilder.mapCodec(instance -> instance.group(
		UUIDUtil.CODEC.fieldOf("owner").forGetter(glue -> glue.owners.getFirst().id()),
		Codec.STRING.optionalFieldOf("ownerName", "").forGetter(glue -> glue.owners.getFirst().name()),
		OWNER_CODEC.listOf().optionalFieldOf("others", List.of()).forGetter(glue -> glue.owners.subList(1, glue.owners.size()))
	).apply(instance, (id, name, others) -> {
		List<Owner> owners = new ArrayList<>();
		owners.add(new Owner(id, name));
		owners.addAll(others);
		return new Glue(owners);
	}));

	public static final Codec<Glue> CODEC = FIELDS.codec();
}
