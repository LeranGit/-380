package rail380.client;

import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.class_1921;
import net.minecraft.class_238;
import net.minecraft.class_2960;
import net.minecraft.class_4588;
import rail380.geometry.Route;

/** Fabric 1.21.1 production (intermediary) entry point. The CPU geometry has no Minecraft dependencies. */
public final class RailRenderer {
    private RailRenderer() {}

    /** nose is measured in the original route coordinates even during the return trip. */
    public record Frame(Route route, double nose, boolean reverse, String variant, boolean inCab, boolean rearSeat,
                        double dwell, double kmh) {
        public Frame(Route route,double nose,boolean reverse,String variant,boolean inCab,boolean rearSeat) {
            this(route,nose,reverse,variant,inCab,rearSeat,0,0);
        }
        public Frame(Route route, double nose, boolean reverse, String variant) {
            this(route, nose, reverse, variant, false, false);
        }
        public Frame(Route route, double nose, boolean reverse, String variant, boolean inCab) {
            this(route, nose, reverse, variant, inCab, false);
        }
    }

    public static void install(Supplier<Frame> supplier) {
        RailScene scene = new RailScene();
        var layer=class_1921.method_23578(class_2960.method_60655("harmony380","textures/track.png"));
        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            Frame frame = supplier.get();
            if (frame == null) {
                scene.clear();
                return;
            }
            var stack = context.matrixStack();
            var consumers = context.consumers();
            if (stack == null || consumers == null) return;
            var camera = context.camera();
            var pos = camera.method_19326(); // Camera.getPos
            var frustum = context.frustum();
            var entry = stack.method_23760(); // MatrixStack.peek: same view transform as block entities
            scene.draw(frame, pos.field_1352, pos.field_1351, pos.field_1350, !camera.method_19333(),
                new RailScene.Output() {
                    class_4588 buffer;
                    @Override public void beginTrack(){buffer=consumers.getBuffer(layer);}
                    @Override public void endTrack(){buffer=consumers.getBuffer(class_1921.method_49042());}
                    @Override public void tex(float x,float y,float z,int c,float u,float v){
                        buffer.method_56824(entry,x,y,z).method_39415(c).method_22913(u,v)
                                .method_60796(0,10).method_22921(240,240).method_22914(0,1,0);
                    }
                    @Override public boolean visible(double x, double y, double z, double r, double below) {
                        return frustum == null || frustum.method_23093(new class_238(x-r, y-below, z-r, x+r, y+r, z+r));
                    }
                    @Override public void vertex(float x, float y, float z, int argb) {
                        buffer.method_56824(entry, x, y, z).method_39415(argb);
                    }
                });
        });
    }
}
