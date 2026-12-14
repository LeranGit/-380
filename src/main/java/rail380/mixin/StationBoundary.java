package rail380.mixin;

import net.minecraft.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import rail380.server.Harmony;

/** Treat the cut-and-cover station's outside wall as a wall for fluid spread. */
@Mixin(value=class_3609.class,remap=false)
abstract class StationBoundary {
    @Inject(method="method_15738",at=@At("RETURN"),cancellable=true,remap=false)
    private void h380$dry(class_1922 view,class_2338 from,class_2680 at,class_2350 face,
                          class_2338 to,class_2680 target,class_3610 state,class_3611 fluid,
                          CallbackInfoReturnable<Boolean> result){
        if(result.getReturnValueZ()&&Harmony.stationBoundary(view,from,to))result.setReturnValue(false);
    }
}
