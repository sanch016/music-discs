package com.musicdiscs.server;

import com.musicdiscs.ModConfig;
import com.musicdiscs.blockentity.RecordLatheBlockEntity;
import com.musicdiscs.data.AudioEntry;
import com.musicdiscs.item.ItemCustomDisc;
import com.musicdiscs.item.ModItems;
import com.musicdiscs.network.UploadAckPayload;
import com.musicdiscs.network.UploadChunkPayload;
import com.musicdiscs.network.UploadResultPayload;
import com.musicdiscs.network.UploadStartPayload;
import com.musicdiscs.util.AudioFileInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Receives an uploaded track and turns it into a disc. Files are streamed to
 * disk, hashed on the fly and only moved into the library when everything
 * matches. Nothing user supplied is ever used as a file name.
 */
public final class UploadManager {

    private static final long TIMEOUT_MS = 60_000L;
    private static final Map<UUID, Session> SESSIONS = new HashMap<>();
    private static final Map<UUID, Long> LAST_UPLOAD = new HashMap<>();

    private UploadManager() {
    }

    public static void start(ServerPlayer player, UploadStartPayload msg) {
        if (!DiscStorage.ready()) {
            result(player, false, "musicdiscs.msg.no_storage");
            return;
        }

        Session previous = SESSIONS.remove(player.getUUID());
        if (previous != null) {
            discard(previous);
        }

        String error = validate(player, msg);
        if (error != null) {
            result(player, false, error);
            return;
        }

        long now = System.currentTimeMillis();
        Long lastUpload = LAST_UPLOAD.get(player.getUUID());
        if (lastUpload != null && ModConfig.uploadCooldownSeconds() > 0
                && now - lastUpload < ModConfig.uploadCooldownSeconds() * 1000L) {
            result(player, false, "musicdiscs.msg.cooldown");
            return;
        }
        LAST_UPLOAD.put(player.getUUID(), now);

        AudioEntry existing = DiscStorage.get(msg.hash());
        if (existing != null && DiscStorage.fileFor(existing).isFile()) {
            String discError = produceDisc(player, msg.pos(), existing, msg.title(), msg.artist(), msg.color(),
                    sanitizePalette(msg.palette()));
            result(player, discError == null, discError == null ? "musicdiscs.msg.disc_created" : discError);
            return;
        }

        try {
            File temp = new File(DiscStorage.directory(),
                    ".upload-" + player.getUUID() + "-" + System.currentTimeMillis() + ".part");
            Session session = new Session();
            session.playerId = player.getUUID();
            session.player = player;
            session.pos = msg.pos().immutable();
            session.hash = msg.hash();
            session.format = msg.format();
            session.title = clean(msg.title());
            session.artist = clean(msg.artist());
            session.color = msg.color() & 0xFFFFFF;
            session.palette = sanitizePalette(msg.palette());
            session.size = msg.size();
            session.temp = temp;
            session.out = new FileOutputStream(temp);
            session.digest = MessageDigest.getInstance("SHA-256");
            session.lastActivity = System.currentTimeMillis();
            SESSIONS.put(player.getUUID(), session);
            PacketDistributor.sendToPlayer(player, new UploadAckPayload(0L, msg.size()));
        } catch (Exception e) {
            result(player, false, "musicdiscs.msg.upload_failed");
        }
    }

    public static void chunk(ServerPlayer player, UploadChunkPayload msg) {
        Session session = SESSIONS.get(player.getUUID());
        if (session == null) {
            result(player, false, "musicdiscs.msg.no_upload");
            return;
        }
        if (!session.hash.equals(msg.hash())) {
            fail(session, "musicdiscs.msg.upload_failed");
            return;
        }
        int length = msg.data().length;
        if (msg.offset() != session.received || length <= 0 || session.received + length > session.size) {
            fail(session, "musicdiscs.msg.upload_failed");
            return;
        }
        try {
            session.out.write(msg.data());
            session.digest.update(msg.data());
            session.received += length;
            session.lastActivity = System.currentTimeMillis();
            PacketDistributor.sendToPlayer(player, new UploadAckPayload(session.received, session.size));
            if (session.received >= session.size) {
                complete(session);
            }
        } catch (IOException e) {
            fail(session, "musicdiscs.msg.upload_failed");
        }
    }

    public static void abort(ServerPlayer player, String hash) {
        Session session = SESSIONS.get(player.getUUID());
        if (session != null && (hash == null || session.hash.equals(hash))) {
            discard(session);
            SESSIONS.remove(player.getUUID());
        }
    }

    public static void abortPlayer(ServerPlayer player) {
        Session session = SESSIONS.remove(player.getUUID());
        if (session != null) {
            discard(session);
        }
    }

    public static void tick() {
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<UUID, Session>> iterator = SESSIONS.entrySet().iterator();
        while (iterator.hasNext()) {
            Session session = iterator.next().getValue();
            if (now - session.lastActivity > TIMEOUT_MS) {
                discard(session);
                iterator.remove();
                result(session.player, false, "musicdiscs.msg.timeout");
            }
        }
    }

    private static void complete(Session session) {
        SESSIONS.remove(session.playerId);
        try {
            session.out.close();
            String actual = AudioFileInfo.toHex(session.digest.digest());
            if (!actual.equalsIgnoreCase(session.hash)) {
                delete(session.temp);
                result(session.player, false, "musicdiscs.msg.hash_mismatch");
                return;
            }

            AudioFileInfo info = AudioFileInfo.read(session.temp, session.format);
            if (!info.ok) {
                delete(session.temp);
                result(session.player, false, info.error.isEmpty() ? "musicdiscs.msg.read_error" : info.error);
                return;
            }
            if (info.durationMs > ModConfig.maxDurationMs()) {
                delete(session.temp);
                result(session.player, false, "musicdiscs.msg.too_long");
                return;
            }
            if (DiscStorage.totalBytes() + info.size > ModConfig.maxLibraryBytes()) {
                delete(session.temp);
                result(session.player, false, "musicdiscs.msg.library_full");
                return;
            }

            AudioEntry entry = new AudioEntry();
            entry.id = session.hash;
            entry.format = session.format;
            entry.size = info.size;
            entry.durationMs = info.durationMs;
            entry.title = !session.title.isEmpty() ? session.title : (!info.title.isEmpty() ? info.title : "Untitled");
            entry.artist = !session.artist.isEmpty() ? session.artist : info.artist;
            entry.uploadedBy = session.player.getGameProfile().getName();
            entry.created = System.currentTimeMillis();

            File target = DiscStorage.fileFor(entry);
            Files.move(session.temp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
            DiscStorage.put(entry);

            String discError = produceDisc(session.player, session.pos, entry, entry.title, entry.artist,
                    session.color, session.palette);
            if (discError == null) {
                result(session.player, true, "musicdiscs.msg.disc_created");
            } else {
                result(session.player, false, discError);
            }
        } catch (Exception e) {
            delete(session.temp);
            result(session.player, false, "musicdiscs.msg.upload_failed");
        }
    }

    private static String validate(ServerPlayer player, UploadStartPayload msg) {
        if (msg.pos() == null || msg.hash() == null || !msg.hash().matches("[0-9a-f]{64}")) {
            return "musicdiscs.msg.upload_failed";
        }
        if (msg.format() == null || !("mp3".equals(msg.format()) || "ogg".equals(msg.format()) || "wav".equals(msg.format()))) {
            return "musicdiscs.msg.bad_format";
        }
        if (msg.size() <= 0L || msg.size() > ModConfig.maxFileBytes()) {
            return "musicdiscs.msg.too_big";
        }
        if (msg.durationMs() <= 0L || msg.durationMs() > ModConfig.maxDurationMs()) {
            return "musicdiscs.msg.too_long";
        }
        if (msg.palette() != null && msg.palette().length > 64) {
            return "musicdiscs.msg.upload_failed";
        }
        if (ModConfig.onlyOps() && !player.hasPermissions(2)) {
            return "musicdiscs.msg.only_ops";
        }
        if (player.distanceToSqr(msg.pos().getX() + 0.5D, msg.pos().getY() + 0.5D, msg.pos().getZ() + 0.5D) > 64.0D) {
            return "musicdiscs.msg.too_far";
        }
        if (!(player.level().getBlockEntity(msg.pos()) instanceof RecordLatheBlockEntity lathe)) {
            return "musicdiscs.msg.no_lathe";
        }
        ItemStack input = lathe.getItem(0);
        if (input.isEmpty() || !input.is(ModItems.BLANK_DISC.get())) {
            return "musicdiscs.msg.no_blank";
        }
        if (!lathe.getItem(1).isEmpty()) {
            return "musicdiscs.msg.output_busy";
        }
        if (SESSIONS.containsKey(player.getUUID())) {
            return "musicdiscs.msg.already_uploading";
        }
        return null;
    }

    private static String produceDisc(ServerPlayer player, BlockPos pos, AudioEntry entry,
                                      String title, String artist, int color, int[] palette) {
        if (!(player.level().getBlockEntity(pos) instanceof RecordLatheBlockEntity lathe)) {
            return "musicdiscs.msg.no_lathe";
        }
        if (!lathe.stillValid(player)) {
            return "musicdiscs.msg.too_far";
        }
        ItemStack input = lathe.getItem(0);
        if (input.isEmpty() || !input.is(ModItems.BLANK_DISC.get())) {
            return "musicdiscs.msg.no_blank";
        }
        if (!lathe.getItem(1).isEmpty()) {
            return "musicdiscs.msg.output_busy";
        }
        ItemStack disc = ItemCustomDisc.create(entry, title, artist, color, palette);
        input.shrink(1);
        if (input.isEmpty()) {
            lathe.setItem(0, ItemStack.EMPTY);
        } else {
            lathe.setItem(0, input);
        }
        lathe.setItem(1, disc);
        return null;
    }

    private static void fail(Session session, String message) {
        SESSIONS.remove(session.playerId);
        discard(session);
        result(session.player, false, message);
    }

    private static void discard(Session session) {
        try {
            if (session.out != null) {
                session.out.close();
            }
        } catch (IOException ignored) {
        }
        delete(session.temp);
    }

    private static void delete(File file) {
        if (file != null && file.isFile()) {
            file.delete();
        }
    }

    private static void result(ServerPlayer player, boolean success, String message) {
        if (player != null) {
            PacketDistributor.sendToPlayer(player, new UploadResultPayload(success, message));
        }
    }

    private static int[] sanitizePalette(int[] palette) {
        if (palette == null || palette.length == 0) {
            return new int[0];
        }
        int[] result = new int[Math.min(64, palette.length)];
        for (int i = 0; i < result.length; i++) {
            result[i] = palette[i] & 0xFFFFFF;
        }
        return result;
    }

    private static String clean(String value) {
        if (value == null) {
            return "";
        }
        String result = value.replace('\u00a7', ' ').replaceAll("\\p{Cntrl}", "").trim();
        return result.length() > 64 ? result.substring(0, 64) : result;
    }

    private static class Session {
        UUID playerId;
        ServerPlayer player;
        BlockPos pos;
        String hash;
        String format;
        String title;
        String artist;
        int color;
        int[] palette;
        long size;
        File temp;
        FileOutputStream out;
        MessageDigest digest;
        long received;
        long lastActivity;
    }
}
