package rail380.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.class_1921;
import net.minecraft.class_290;
import net.minecraft.class_293;

/** Use vanilla's position/colour program, target and depth test, but never
 * deposit transparent surfaces in the depth buffer. Draw as one sorted batch. */
final class WindowLayer extends class_1921 {
    WindowLayer(){
        super("harmony380_windows",class_290.field_1576,class_293.class_5596.field_27382,65536,false,true,
            ()->{class_1921.method_49042().method_23516();RenderSystem.depthMask(false);},
            ()->{RenderSystem.depthMask(true);class_1921.method_49042().method_23518();});
    }
}
