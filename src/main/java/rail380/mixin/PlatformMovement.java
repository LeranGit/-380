package rail380.mixin;
import net.minecraft.*;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import rail380.server.Platform;
@Mixin(value=class_1297.class,remap=false)
abstract class PlatformMovement {
    @Inject(method="method_59920",at=@At("RETURN"),cancellable=true,remap=false)
    private static void h380$platform(class_1297 entity,class_1937 world,List<class_265> others,
            class_238 swept,CallbackInfoReturnable<List<class_265>> ret){
        if(entity==null || rail380.server.DeckMotion.active(entity) || entity instanceof class_1531 || entity.method_7325() || entity.method_5854()!=null
                || !world.method_27983().equals(class_1937.field_25179))return;
        var original=ret.getReturnValue();
        var withFloor=Platform.shapes(world.field_9236,swept,original);
        withFloor=Platform.fareShapes(entity,world.field_9236,swept,withFloor);
        if(withFloor!=original)ret.setReturnValue(withFloor);
    }
}
