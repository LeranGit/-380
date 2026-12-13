package rail380.mixin;

import net.minecraft.class_310;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import rail380.client.Cab;

/** The tap moves with the train and has no vanilla block hitbox. */
@Mixin(value=class_310.class,remap=false)
abstract class BottleUse {
    @Inject(method="method_1583",at=@At("HEAD"),cancellable=true,remap=false)
    private void h380$useBottle(CallbackInfo info){
        if(Cab.useBottle((class_310)(Object)this))info.cancel();
    }
}
