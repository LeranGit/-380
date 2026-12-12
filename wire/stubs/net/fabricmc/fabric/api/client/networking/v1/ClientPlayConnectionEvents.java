package net.fabricmc.fabric.api.client.networking.v1;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.*;
public final class ClientPlayConnectionEvents {
    public interface Disconnect { void onPlayDisconnect(class_634 handler, class_310 client); }
    public static final Event<Disconnect> DISCONNECT = null;
}
