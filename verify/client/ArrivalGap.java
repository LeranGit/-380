package test.off;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import rail380.app.LiftMotion;
import java.nio.ByteBuffer;

/** Independent client-only fault fixture. Four consecutive exact upper
 * landing frames may be omitted; no player position/state is forged. */
@Mixin(value=LiftMotion.class,remap=false)
abstract class ArrivalGap {
    private static int omitted;
    @Inject(method="receive",at=@At("HEAD"),cancellable=true)
    private static void modelConsecutiveMissingFrames(byte[] p,CallbackInfoReturnable<Boolean> out){
        if(!Boolean.getBoolean("h380.lab.landingGap")||omitted>=4||p.length!=7||p[0]!=LiftMotion.TAG||p[1]!=2
            ||ByteBuffer.wrap(p).getShort(2)!=LiftMotion.TOP)return;
        // The old frame can still be used by the client for horizontal
        // prediction; the next valid frame arrives through the normal path.
        System.out.println("LIFT_GAP omitted "+(++omitted)+" dockingRider="+(p[6]==1)+" phase="+p[5]);
        out.setReturnValue(true);
    }
}
