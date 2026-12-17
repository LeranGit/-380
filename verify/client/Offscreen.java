package test.off;
import net.minecraft.class_1041;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(class_1041.class)
public class Offscreen {
 @Inject(method="<init>",at=@At(value="INVOKE",target="Lorg/lwjgl/glfw/GLFW;glfwCreateWindow(IILjava/lang/CharSequence;JJ)J",remap=false))
 private void prepare(CallbackInfo ci) {
  GLFW.glfwWindowHint(GLFW.GLFW_OPENGL_FORWARD_COMPAT,0);
  GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_CREATION_API,GLFW.GLFW_OSMESA_CONTEXT_API);
 }
}
