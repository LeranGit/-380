package net.fabricmc.fabric.api.client.networking.v1;
import net.minecraft.class_8710;
public final class ClientPlayNetworking {
    public interface Context {}
    public interface PlayPayloadHandler<T extends class_8710> {
        void receive(T payload, Context context);
    }
    public static <T extends class_8710> boolean registerGlobalReceiver(
        class_8710.class_9154<T> id, PlayPayloadHandler<T> handler) { throw new AssertionError(); }
}
