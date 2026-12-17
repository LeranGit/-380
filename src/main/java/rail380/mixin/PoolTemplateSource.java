package rail380.mixin;

import com.mojang.datafixers.util.Either;
import net.minecraft.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value=class_3781.class,remap=false)
public interface PoolTemplateSource {
    @Accessor(value="field_24015",remap=false)
    Either<class_2960,class_3499> h380$template();
}
