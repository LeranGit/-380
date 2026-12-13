package rail380.mixin;

import java.util.List;
import net.minecraft.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import rail380.server.Platform;

/** Sneaking tests support separately, before the ordinary movement sweep.
 * Preserve the vanilla edge stop except above a real mod collision surface. */
@Mixin(value=class_1657.class,remap=false)
abstract class PlatformSneak {
    @Inject(method="method_59818",at=@At("RETURN"),cancellable=true,remap=false)
    private void h380$support(double dx,double dz,float step,CallbackInfoReturnable<Boolean> ret){
        if(!ret.getReturnValue())return;
        var p=(class_1657)(Object)this;
        var world=p.method_37908();
        if(p.method_7325()||p.method_5854()!=null||!world.method_27983().equals(class_1937.field_25179))return;
        var b=p.method_5829();
        var probe=new class_238(b.field_1323+dx,b.field_1322-step-1e-5,b.field_1321+dz,
                               b.field_1320+dx,b.field_1322,b.field_1324+dz);
        if(!Platform.shapes(world.field_9236,probe,List.of()).isEmpty())ret.setReturnValue(false);
    }
}
