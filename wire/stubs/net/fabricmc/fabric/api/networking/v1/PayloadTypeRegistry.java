package net.fabricmc.fabric.api.networking.v1;
import net.minecraft.*;
public interface PayloadTypeRegistry<B extends class_2540> {
    static PayloadTypeRegistry<class_9129> playS2C() { throw new AssertionError(); }
    <T extends class_8710> class_8710.class_9155<? super B,T> register(
        class_8710.class_9154<T> id, class_9139<? super B,T> codec);
}
