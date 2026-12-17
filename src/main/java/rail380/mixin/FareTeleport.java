package rail380.mixin;

import net.minecraft.class_3222;
import net.minecraft.class_3244;
import net.minecraft.class_2709;
import net.minecraft.class_2828;
import java.util.Set;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import rail380.server.Harmony;

@Mixin(class_3244.class)
public abstract class FareTeleport {
    @Shadow public class_3222 field_14140;

    // On the server thread, retain vanilla X/Z, look, packet validity and
    // normal collision. A moving lift owns only the already-resolved Y.
    @Redirect(method="method_12063",at=@At(value="INVOKE",target="Lnet/minecraft/class_2828;method_12268(D)D",ordinal=1))
    private double harmony380$liftY(class_2828 packet,double defaultY){
        return Harmony.liftY(field_14140,packet.method_12268(defaultY),packet.method_36171());
    }

    // Enter/exit evidence must be two ordinary movement samples, not a pair
    // bracketing a /tp, pearl, correction, lift transfer or player restore.
    @Inject(method="method_14360",at=@At("HEAD"))
    private void harmony380$positionSync(double x,double y,double z,float yaw,float pitch,Set<class_2709> flags,CallbackInfo ci){
        Harmony.passengerTeleport(field_14140);
    }
}
