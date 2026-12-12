package rail380.wire;

import java.util.Objects;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** Physical client only. Fabric delivers each decoded payload on the render thread. */
public final class Receiver {
    private Receiver() {}

    public static void install(Consumer<byte[]> receiver, Runnable onDisconnect) {
        Objects.requireNonNull(receiver);
        Objects.requireNonNull(onDisconnect);
        boolean ok = ClientPlayNetworking.registerGlobalReceiver(
            Link.ID, (frame, context) -> receiver.accept(frame.bytes()));
        if (!ok) throw new IllegalStateException("Duplicate Harmony380 S2C handler");
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> onDisconnect.run());
    }
}
