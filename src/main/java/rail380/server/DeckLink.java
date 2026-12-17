package rail380.server;

import net.minecraft.*;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import java.util.function.BiConsumer;

/** Additive handshake and five-byte control: the client can never specify a
 * position, speed, player identity, train, access right, or destination. */
public final class DeckLink {
    private DeckLink(){}
    public static final class_8710.class_9154<Keys> ID=
        new class_8710.class_9154<>(class_2960.method_60655("harmony380","floor_v1"));
    private static final class_9139<class_2540,Keys> CODEC=class_9139.method_56437(
        (b,k)->{b.writeInt(k.lease);b.writeByte(k.buttons);},
        b->new Keys(b.readInt(),b.readByte()));
    public record Keys(int lease,byte buttons) implements class_8710 {
        @Override public class_8710.class_9154<Keys> method_56479(){return ID;}
        public boolean valid(){return lease<0 && (buttons&~31)==0 && (buttons&3)!=3 && (buttons&12)!=12;}
        int forward(){return (buttons&1)-((buttons>>1)&1);}
        int side(){return ((buttons>>2)&1)-((buttons>>3)&1);}
        boolean jump(){return (buttons&16)!=0;}
    }
    public static void install(BiConsumer<class_3222,Keys> accept){
        PayloadTypeRegistry.playS2C().register(ID,CODEC);
        PayloadTypeRegistry.playC2S().register(ID,CODEC);
        if(!ServerPlayNetworking.registerGlobalReceiver(ID,(input,ctx)->{
            if(input.valid())accept.accept(ctx.player(),input);
        }))throw new IllegalStateException("Duplicate floor controls");
    }
    public static boolean compatible(class_3222 player){
        return ServerPlayNetworking.canSend(player,ID);
    }
}

