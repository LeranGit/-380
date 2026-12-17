package rail380.server;

import net.minecraft.*;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

/** A version handshake. The server never accepts lift positions or clicks on
 * this channel: it validates interactions from the ordinary game state. */
public record LiftLink() implements class_8710 {
    public static final class_8710.class_9154<LiftLink> ID=
        new class_8710.class_9154<>(class_2960.method_60655("harmony380","physical_lift_v3"));
    @Override public class_8710.class_9154<LiftLink> method_56479(){return ID;}
    static void install(){PayloadTypeRegistry.playS2C().register(ID,class_9139.method_56431(new LiftLink()));}
    static boolean compatible(class_3222 player){return ServerPlayNetworking.canSend(player,ID);}
}

