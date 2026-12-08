package com.musicdiscs.server;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.musicdiscs.data.AudioEntry;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

public final class CommandMusicDiscs {

    private CommandMusicDiscs() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("musicdiscs")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("list").executes(context -> list(context.getSource())))
                .then(Commands.literal("info")
                        .then(Commands.argument("id", StringArgumentType.word())
                                .executes(context -> info(context.getSource(),
                                        StringArgumentType.getString(context, "id")))))
                .then(Commands.literal("delete")
                        .then(Commands.argument("id", StringArgumentType.word())
                                .executes(context -> delete(context.getSource(),
                                        StringArgumentType.getString(context, "id"))))));
    }

    private static int list(CommandSourceStack source) {
        List<AudioEntry> entries = new ArrayList<>(DiscStorage.all());
        if (entries.isEmpty()) {
            source.sendSuccess(() -> Component.literal("The music library is empty."), false);
            return 1;
        }
        source.sendSuccess(() -> Component.literal("Tracks: " + entries.size()), false);
        for (AudioEntry entry : entries) {
            String id = entry.id.length() > 8 ? entry.id.substring(0, 8) : entry.id;
            source.sendSuccess(() -> Component.literal(id).withStyle(ChatFormatting.YELLOW)
                    .append(Component.literal(" | " + entry.title + " | " + entry.format + " | "
                            + (entry.size / 1024L) + " KB | " + (entry.durationMs / 1000L) + " s | by "
                            + entry.uploadedBy).withStyle(ChatFormatting.GRAY)), false);
        }
        return 1;
    }

    private static int info(CommandSourceStack source, String token) {
        AudioEntry entry = find(token);
        if (entry == null) {
            source.sendFailure(Component.literal("Track not found: " + token));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("id: " + entry.id), false);
        source.sendSuccess(() -> Component.literal("title: " + entry.title), false);
        source.sendSuccess(() -> Component.literal("artist: " + entry.artist), false);
        source.sendSuccess(() -> Component.literal("format: " + entry.format + ", size: " + entry.size
                + " bytes, duration: " + entry.durationMs + " ms"), false);
        source.sendSuccess(() -> Component.literal("uploaded by: " + entry.uploadedBy), false);
        return 1;
    }

    private static int delete(CommandSourceStack source, String token) {
        AudioEntry entry = find(token);
        if (entry == null) {
            source.sendFailure(Component.literal("Track not found: " + token));
            return 0;
        }
        if (DiscStorage.remove(entry.id)) {
            source.sendSuccess(() -> Component.literal("Deleted " + entry.id + " (" + entry.title
                    + "). Existing discs will no longer play."), false);
            return 1;
        }
        source.sendFailure(Component.literal("Could not delete " + entry.id));
        return 0;
    }

    private static AudioEntry find(String token) {
        AudioEntry exact = DiscStorage.get(token);
        if (exact != null) {
            return exact;
        }
        for (AudioEntry entry : DiscStorage.all()) {
            if (entry.id.startsWith(token)) {
                return entry;
            }
        }
        return null;
    }
}
