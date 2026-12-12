"""Offline contract test. No game, Netty pipeline, compression or sockets are involved."""
from pathlib import Path
from subprocess import run
from tempfile import TemporaryDirectory

HERE = Path(__file__).resolve().parent

# Generate temporary in-memory doubles. Production sources compile first, against
# stubs only. The second javac invocation substitutes compatible implementations.
with TemporaryDirectory(dir=HERE) as scratch:
    root = Path(scratch)
    classes = root / 'classes'
    api = root / 'api'
    mock = root / 'mock'
    src = HERE / 'src/main/java'
    javac = ['java', '-m', 'jdk.compiler/com.sun.tools.javac.Main', '-Xlint:all', '-Werror']
    api.mkdir()
    mock.mkdir()

    def emit(name, body, out=mock):
        (out / (name + '.java')).write_text(body, encoding='utf-8')

    # These shared types normally come from the top-level signature set.
    for name in ['class_310', 'class_3222']:
        emit(name, f'package net.minecraft; public class {name} {{}}', api)
    emit('Event', 'package net.fabricmc.fabric.api.event; public abstract class Event<T> {'
         'public abstract void register(T listener);}', api)
    run([*javac, '-d', classes, *api.glob('*.java'), *(HERE/'stubs').rglob('*.java'),
         *src.rglob('*.java')], check=True)
    assert b'/client/' not in (classes/'rail380/wire/Link.class').read_bytes()

    emit('class_2960', '''package net.minecraft;
public record class_2960(String name) {
    public static class_2960 method_60655(String ns, String path) { return new class_2960(ns+":"+path); }
}''')
    emit('class_2540', '''package net.minecraft;
public class class_2540 {
    byte[] b;
    public class_2540 method_10813(byte[] bytes) { b=bytes.clone(); return this; }
    public byte[] method_10803(int max) {
        if(b.length>max) throw new IllegalArgumentException();
        return b.clone();
    }
}''')
    emit('class_9139', '''package net.minecraft;
public interface class_9139<B,V> extends class_9141<B,V>, class_9142<B,V> {
    static <B,V> class_9139<B,V> method_56437(class_9142<B,V> enc, class_9141<B,V> dec) {
        return new class_9139<>() {
            public void encode(B b, V v){enc.encode(b,v);}
            public V decode(B b){return dec.decode(b);}
        };
    }
}''')
    server = 'package net.fabricmc.fabric.api.networking.v1; import net.minecraft.*;'
    client = 'package net.fabricmc.fabric.api.client.networking.v1; import net.minecraft.*;'
    emit('PayloadTypeRegistry', server + '''
public interface PayloadTypeRegistry<B extends class_2540> {
    Queue QUEUE = new Queue();
    static PayloadTypeRegistry<class_9129> playS2C(){return QUEUE;}
    <T extends class_8710> class_8710.class_9155<? super B,T> register(
        class_8710.class_9154<T> id, class_9139<? super B,T> codec);
    final class Queue implements PayloadTypeRegistry<class_9129> {
        public class_8710.class_9154<?> registered;
        public class_9139<? super class_9129,?> stored;
        public <T extends class_8710> class_8710.class_9155<? super class_9129,T> register(
                class_8710.class_9154<T> id, class_9139<? super class_9129,T> codec){
            registered=id; stored=codec; return new class_8710.class_9155<>(id,codec);
        }
    }
}''')
    emit('ServerPlayNetworking', server + '''
public final class ServerPlayNetworking {
    public static boolean ready;
    public static class_8710 sent;
    public static boolean canSend(class_3222 p, class_8710.class_9154<?> id){
        return ready && id==PayloadTypeRegistry.QUEUE.registered;
    }
    public static void send(class_3222 p, class_8710 payload){sent=payload;}
}''')
    emit('ClientPlayNetworking', client + '''
public final class ClientPlayNetworking {
    public interface Context {}
    public interface PlayPayloadHandler<T extends class_8710> { void receive(T p,Context c); }
    public static PlayPayloadHandler<?> inbox;
    public static <T extends class_8710> boolean registerGlobalReceiver(
            class_8710.class_9154<T> id, PlayPayloadHandler<T> h){
        if(inbox!=null || id!=net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.QUEUE.registered)
            return false;
        inbox=h;
        return true;
    }
}''')
    emit('ClientPlayConnectionEvents', client + '''
import net.fabricmc.fabric.api.event.Event;
public final class ClientPlayConnectionEvents {
    public interface Disconnect { void onPlayDisconnect(class_634 handler, class_310 client); }
    public static Disconnect close;
    public static final Event<Disconnect> DISCONNECT = new Event<>() {
        public void register(Disconnect d){close=d;}
    };
}''')
    emit('Loop', '''package rail380.wire;
import java.util.*;
import net.minecraft.*;
import net.fabricmc.fabric.api.networking.v1.*;
import net.fabricmc.fabric.api.client.networking.v1.*;
public final class Loop {
    static byte[] got;
    static int closed;
    @SuppressWarnings("unchecked")
    public static void main(String[] args) {
        Link.install();
        assert Link.ID.id().name().equals("harmony380:train_v1");
        Receiver.install(bytes -> got=bytes, () -> closed++);
        try { Receiver.install(b -> {}, () -> {}); throw new AssertionError(); }
        catch(IllegalStateException expected) {}
        assert !Link.send(null,new byte[1]);
        ServerPlayNetworking.ready=true;
        assert !Link.send(null,new byte[16384]) && ServerPlayNetworking.sent==null;
        var codec=(class_9139<? super class_9129,Link.Frame>)PayloadTypeRegistry.QUEUE.stored;
        var receive=(ClientPlayNetworking.PlayPayloadHandler<Link.Frame>)ClientPlayNetworking.inbox;
        var rand=new Random(380);
        long total=0;
        for(int i=0; i<1000; i++){
            int n=i==0?0:i==1?16383:rand.nextInt(16384);
            byte[] x=new byte[n];
            rand.nextBytes(x);
            var expected=x.clone();
            assert Link.send(null,x);
            Arrays.fill(x,(byte)0);
            var buf=new class_9129();
            assert ServerPlayNetworking.sent.method_56479()==Link.ID;
            codec.encode(buf,(Link.Frame)ServerPlayNetworking.sent);
            got=null;
            receive.receive(codec.decode(buf),null);
            assert Arrays.equals(expected,got);
            total+=n;
        }
        var bad=new class_9129();
        bad.method_10813(new byte[16384]);
        try { codec.decode(bad); throw new AssertionError(); }
        catch (IllegalArgumentException expected) {}
        ClientPlayConnectionEvents.close.onPlayDisconnect(null,null);
        assert closed==1;
        System.out.println("wire: 1000 simulated round trips, "+total+" bytes + guarded paths OK");
    }
}''')
    run([*javac, '-cp', classes, '-d', classes, *mock.glob('*.java')], check=True)
    run(['java', '-ea', '-cp', classes, 'rail380.wire.Loop'], check=True)
