package justfatlard.kragle;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.arguments.StringArgument;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.commands.arguments.coordinates.ColumnPosArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ColumnPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.NameAndId;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;

import net.minecraft.commands.CommandPermissionLevels;
/**
 * {@code /kragle} glues an area whole, for the players it names; {@code /unkragle} takes the glue off
 * one. Operators only: a bottle is one block, and this is every block there is in a box.
 *
 * <pre>
 * /kragle &lt;from&gt; &lt;to&gt; [owners...]            a box of blocks
 * /kragle columns &lt;from&gt; &lt;to&gt; [owners...]    whole columns, bottom of the world to the top
 * /kragle list                                the glued areas in this dimension
 * /unkragle &lt;from&gt; &lt;to&gt;
 * /unkragle columns &lt;from&gt; &lt;to&gt;
 * </pre>
 *
 * <p>Owners are player names, any who have been on the server; with none, the area is the glue of
 * whoever runs the command. Everything already glued in the box, single blocks, older areas and mobs,
 * is glued for the new owners instead, so afterwards the box is theirs and nobody else's.
 */
final class KragleCommands {
	private KragleCommands() {}

	private static final SimpleCommandExceptionType NO_OWNER = new SimpleCommandExceptionType(
		Component.literal("Name who the glue belongs to: /kragle <from> <to> <player> [player...]"));
	private static final DynamicCommandExceptionType UNKNOWN = new DynamicCommandExceptionType(name ->
		Component.literal("Nobody called " + name + " has been on this server"));

	/** Names of players online, offered for the word being typed. */
	private static final SuggestionProvider<CommandSourceStack> PLAYERS = SuggestionProviders.serverOnly((server, context, builder) -> {
		String typed = builder.getRemaining();
		int cut = Math.max(typed.lastIndexOf(' '), typed.lastIndexOf(',')) + 1;
		var word = builder.createOffset(builder.getStart() + cut);
		return SuggestionContext.suggest(server.getPlayerNames(), word);
	});

	static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("kragle")
			.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
			.then(Commands.literal("list").executes(context -> list(context.getSource())))
			.then(Commands.literal("columns")
				.then(Commands.argument("from", ColumnPosArgument.columnPos())
					.then(Commands.argument("to", ColumnPosArgument.columnPos())
						.executes(context -> glue(context, columns(context), ""))
						.then(Commands.argument("owners", StringArgument.greedyString()).suggests(PLAYERS)
							.executes(context -> glue(context, columns(context), StringArgument.getString(context, "owners")))))))
			.then(Commands.argument("from", BlockPosArgument.blockPos())
				.then(Commands.argument("to", BlockPosArgument.blockPos())
					.executes(context -> glue(context, blocks(context), ""))
					.then(Commands.argument("owners", StringArgument.greedyString()).suggests(PLAYERS)
						.executes(context -> glue(context, blocks(context), StringArgument.getString(context, "owners")))))));

		dispatcher.register(Commands.literal("unkragle")
			.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
			.then(Commands.literal("columns")
				.then(Commands.argument("from", ColumnPosArgument.columnPos())
					.then(Commands.argument("to", ColumnPosArgument.columnPos())
						.executes(context -> unglue(context.getSource(), columns(context))))))
			.then(Commands.argument("from", BlockPosArgument.blockPos())
				.then(Commands.argument("to", BlockPosArgument.blockPos())
					.executes(context -> unglue(context.getSource(), blocks(context))))));
	}

	/** The box between two corners, cut to the height the world has: nothing is above or below it. */
	private static Box blocks(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		ServerLevel level = context.getSource().getLevel();
		Box box = Box.corners(BlockPosArgument.getBlockPos(context, "from"), BlockPosArgument.getBlockPos(context, "to"));
		int minY = Math.max(box.minY(), level.getMinY()), maxY = Math.min(box.maxY(), level.getMaxY());
		if (minY > maxY) throw BlockPosArgument.ERROR_OUT_OF_WORLD.create();
		return new Box(box.minX(), minY, box.minZ(), box.maxX(), maxY, box.maxZ());
	}

	private static Box columns(CommandContext<CommandSourceStack> context) {
		ServerLevel level = context.getSource().getLevel();
		ColumnPos a = ColumnPosArgument.getColumnPos(context, "from"), b = ColumnPosArgument.getColumnPos(context, "to");
		return new Box(Math.min(a.x(), b.x()), level.getMinY(), Math.min(a.z(), b.z()),
			Math.max(a.x(), b.x()), level.getMaxY(), Math.max(a.z(), b.z()));
	}

	private static int glue(CommandContext<CommandSourceStack> context, Box box, String named) throws CommandSyntaxException {
		CommandSourceStack source = context.getSource();
		ServerLevel level = source.getLevel();
		Glue glue = owners(source, named);

		KragleMarks.Changed taken = KragleMarks.get(level).glueArea(box, glue);
		int mobs = 0;
		for (LivingEntity mob : level.getEntitiesOfClass(LivingEntity.class, aabb(box), KragleMobs::mayGlue)) {
			KragleMobs.glue(mob, glue);
			mobs++;
		}
		Bottle.drop(level, box);

		int glued = mobs;
		source.sendSuccess(() -> Component.literal("Kragled " + describe(box) + " for " + glue.names()
			+ (glued > 0 ? ", and " + glued + (glued == 1 ? " mob" : " mobs") + " in it" : "")
			+ took(taken)), true);
		return glued + 1;
	}

	private static int unglue(CommandSourceStack source, Box box) {
		ServerLevel level = source.getLevel();
		KragleMarks.Changed undone = KragleMarks.get(level).unglueArea(box);
		int mobs = 0;
		for (LivingEntity mob : level.getEntitiesOfClass(LivingEntity.class, aabb(box), entity -> KragleMobs.ownerOf(entity) != null)) {
			mob.removeAttached(KragleMobs.GLUED);
			mobs++;
		}
		Bottle.dissolve(level, box);

		int unglued = mobs;
		List<String> parts = new ArrayList<>();
		if (undone.areas() > 0) parts.add(undone.areas() + (undone.areas() == 1 ? " glued area" : " glued areas"));
		if (undone.blocks() > 0) parts.add(undone.blocks() + (undone.blocks() == 1 ? " glued block" : " glued blocks"));
		if (unglued > 0) parts.add(unglued + (unglued == 1 ? " glued mob" : " glued mobs"));
		source.sendSuccess(() -> Component.literal(parts.isEmpty()
			? "Nothing was glued in " + describe(box)
			: "Unkragled " + describe(box) + ": " + String.join(", ", parts)), true);
		return undone.areas() + undone.blocks() + unglued;
	}

	private static int list(CommandSourceStack source) {
		List<KragleMarks.Area> areas = KragleMarks.get(source.getLevel()).areas();
		if (areas.isEmpty()) {
			source.sendSuccess(() -> Component.literal("No areas are kragled in this dimension"), false);
			return 0;
		}
		source.sendSuccess(() -> Component.literal(areas.size() + (areas.size() == 1 ? " kragled area:" : " kragled areas:")), false);
		for (KragleMarks.Area area : areas) {
			source.sendSuccess(() -> Component.literal("  " + describe(area.box()) + ", " + area.glue().names()), false);
		}
		return areas.size();
	}

	/**
	 * The owners named, or whoever runs the command. Online players first, then anyone the server has
	 * seen, so a name is spelled as its player spells it.
	 */
	private static Glue owners(CommandSourceStack source, String named) throws CommandSyntaxException {
		Map<java.util.UUID, Glue.Owner> owners = new LinkedHashMap<>();
		for (String name : named.split("[\\s,]+")) {
			if (name.isEmpty()) continue;
			ServerPlayer online = source.getServer().getPlayerList().getPlayerByName(name);
			Optional<NameAndId> known = online != null
				? Optional.of(new NameAndId(online.getGameProfile()))
				: source.getServer().services().nameToIdCache().get(name);
			NameAndId who = known.orElseThrow(() -> UNKNOWN.create(name));
			owners.putIfAbsent(who.id(), new Glue.Owner(who.id(), who.name()));
		}
		if (owners.isEmpty()) {
			ServerPlayer runner = source.getPlayer();
			if (runner == null) throw NO_OWNER.create();
			owners.put(runner.getUUID(), new Glue.Owner(runner.getUUID(), runner.getName().getString()));
		}
		return new Glue(List.copyOf(owners.values()));
	}

	private static String took(KragleMarks.Changed taken) {
		List<String> parts = new ArrayList<>();
		if (taken.areas() > 0) parts.add(taken.areas() + (taken.areas() == 1 ? " glued area" : " glued areas"));
		if (taken.blocks() > 0) parts.add(taken.blocks() + (taken.blocks() == 1 ? " glued block" : " glued blocks"));
		return parts.isEmpty() ? "" : ", in place of " + String.join(" and ", parts) + " already there";
	}

	private static AABB aabb(Box box) {
		return new AABB(box.minX(), box.minY(), box.minZ(), box.maxX() + 1, box.maxY() + 1, box.maxZ() + 1);
	}

	static String describe(Box box) {
		return String.format(Locale.ROOT, "%d %d %d to %d %d %d (%,d blocks)", box.minX(), box.minY(), box.minZ(),
			box.maxX(), box.maxY(), box.maxZ(), box.volume());
	}
}
