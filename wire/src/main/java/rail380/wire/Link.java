package rail380.wire;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.class_2540; // PacketByteBuf
import net.minecraft.class_2960; // Identifier
import net.minecraft.class_3222; // ServerPlayerEntity
import net.minecraft.class_8710; // CustomPayload
import net.minecraft.class_9139; // PacketCodec

/** One bounded play channel. Load this class on both physical sides. */
public final class Link {
    public static final int MAX_BYTES = 16 * 1024 - 1;
    static final class_8710.class_9154<Frame> ID =
        new class_8710.class_9154<>(class_2960.method_60655("harmony380", "train_v1"));

    // Use only PacketByteBuf operations. A RegistryByteBuf is valid here too.
    private static final class_9139<class_2540, Frame> CODEC = class_9139.method_56437(
        (buf, frame) -> buf.method_10813(frame.bytes()),
        buf -> new Frame(buf.method_10803(MAX_BYTES))
    );

    private Link() {}

    /** Call once in the common initializer, before the client installs Receiver. */
    public static void install() {
        PayloadTypeRegistry.playS2C().register(ID, CODEC);
    }

    /** Called on the server thread. No packet is queued if this returns false. */
    public static boolean send(class_3222 player, byte[] data) {
        if (data.length > MAX_BYTES || !ServerPlayNetworking.canSend(player, ID)) return false;
        // Encoding can run later on a different thread. The sender may reuse its array.
        ServerPlayNetworking.send(player, new Frame(data.clone()));
        return true;
    }

    record Frame(byte[] bytes) implements class_8710 {
        @Override public class_8710.class_9154<Frame> method_56479() {
            return ID;
        }
    }
}
