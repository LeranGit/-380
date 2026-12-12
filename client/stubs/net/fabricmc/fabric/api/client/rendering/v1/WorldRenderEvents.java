package net.fabricmc.fabric.api.client.rendering.v1;
import net.fabricmc.fabric.api.event.Event;
public final class WorldRenderEvents {
    public static final Event<AfterEntities> AFTER_ENTITIES = null;
    public interface AfterEntities { void afterEntities(WorldRenderContext context); }
}
