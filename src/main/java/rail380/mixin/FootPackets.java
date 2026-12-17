package rail380.mixin;

import net.minecraft.class_746;
import rail380.client.Cab;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=class_746.class,remap=false)
abstract class FootPackets {
    // Vanilla crouch is the vehicle dismount binding. In an actual
    // passenger chair it must return to the footwell, not the track.
    @Inject(method="method_6007",at=@At(value="INVOKE",target="Lnet/minecraft/class_744;method_3129(ZF)V",shift=At.Shift.AFTER),remap=false)
    private void h380$rise(CallbackInfo ci){
        Cab.requestRise((class_746)(Object)this);
    }
    // Keep vanilla sprint and sneak transitions; replace only position updates.
    @Inject(method="method_3136",at=@At(value="INVOKE",target="Lnet/minecraft/class_746;method_3134()Z",ordinal=0),cancellable=true,remap=false)
    private void h380$floor(CallbackInfo ci){
        if(Cab.floorInput((class_746)(Object)this))ci.cancel();
    }
}

