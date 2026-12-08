package com.musicdiscs.common;

import com.musicdiscs.data.AudioEntry;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;

import java.util.ArrayList;
import java.util.List;

public class CommandMusicDiscs extends CommandBase {

    @Override
    public String getName() {
        return "musicdiscs";
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "/musicdiscs <list|info|delete> [id]";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        if (args.length == 0) {
            send(sender, getUsage(sender));
            return;
        }
        String sub = args[0].toLowerCase();
        if ("list".equals(sub)) {
            List<AudioEntry> entries = new ArrayList<>(DiscStorage.all());
            if (entries.isEmpty()) {
                send(sender, "The music library is empty.");
                return;
            }
            send(sender, "Tracks: " + entries.size());
            for (AudioEntry entry : entries) {
                String id = entry.id.length() > 8 ? entry.id.substring(0, 8) : entry.id;
                send(sender, TextFormatting.YELLOW + id + TextFormatting.GRAY + " | "
                        + entry.title + " | " + entry.format + " | "
                        + (entry.size / 1024L) + " KB | " + (entry.durationMs / 1000L) + " s | by " + entry.uploadedBy);
            }
            return;
        }
        if ("info".equals(sub)) {
            if (args.length < 2) {
                throw new CommandException(getUsage(sender));
            }
            AudioEntry entry = find(args[1]);
            if (entry == null) {
                throw new CommandException("Track not found: " + args[1]);
            }
            send(sender, "id: " + entry.id);
            send(sender, "title: " + entry.title);
            send(sender, "artist: " + entry.artist);
            send(sender, "format: " + entry.format + ", size: " + entry.size + " bytes, duration: " + entry.durationMs + " ms");
            send(sender, "uploaded by: " + entry.uploadedBy);
            return;
        }
        if ("delete".equals(sub) || "remove".equals(sub)) {
            if (args.length < 2) {
                throw new CommandException(getUsage(sender));
            }
            AudioEntry entry = find(args[1]);
            if (entry == null) {
                throw new CommandException("Track not found: " + args[1]);
            }
            if (DiscStorage.remove(entry.id)) {
                send(sender, "Deleted " + entry.id + " (" + entry.title + "). Existing discs will no longer play.");
            } else {
                throw new CommandException("Could not delete " + entry.id);
            }
            return;
        }
        send(sender, getUsage(sender));
    }

    private AudioEntry find(String token) {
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

    private void send(ICommandSender sender, String message) {
        sender.sendMessage(new TextComponentString(message));
    }
}
