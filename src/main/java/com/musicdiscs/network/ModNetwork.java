package com.musicdiscs.network;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class ModNetwork {

    private static final String PROTOCOL_VERSION = "1";

    private ModNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION);

        registrar.playToServer(UploadStartPayload.TYPE, UploadStartPayload.STREAM_CODEC, UploadStartPayload::handle);
        registrar.playToServer(UploadChunkPayload.TYPE, UploadChunkPayload.STREAM_CODEC, UploadChunkPayload::handle);
        registrar.playToServer(UploadAbortPayload.TYPE, UploadAbortPayload.STREAM_CODEC, UploadAbortPayload::handle);
        registrar.playToServer(RequestDiscPayload.TYPE, RequestDiscPayload.STREAM_CODEC, RequestDiscPayload::handle);

        registrar.playToClient(UploadAckPayload.TYPE, UploadAckPayload.STREAM_CODEC, UploadAckPayload::handle);
        registrar.playToClient(UploadResultPayload.TYPE, UploadResultPayload.STREAM_CODEC, UploadResultPayload::handle);
        registrar.playToClient(DiscChunkPayload.TYPE, DiscChunkPayload.STREAM_CODEC, DiscChunkPayload::handle);
        registrar.playToClient(PlayPayload.TYPE, PlayPayload.STREAM_CODEC, PlayPayload::handle);
        registrar.playToClient(StopPayload.TYPE, StopPayload.STREAM_CODEC, StopPayload::handle);
        registrar.playToClient(PortablePlayPayload.TYPE, PortablePlayPayload.STREAM_CODEC, PortablePlayPayload::handle);
        registrar.playToClient(PortableStopPayload.TYPE, PortableStopPayload.STREAM_CODEC, PortableStopPayload::handle);
        registrar.playToClient(ConfigPayload.TYPE, ConfigPayload.STREAM_CODEC, ConfigPayload::handle);
    }
}
