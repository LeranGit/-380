package rail380.client;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.StreamTokenizer;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import rail380.app.Seating;

/** Strict reader for art/build.py's generated, fixed-schema, decimal-only box arrays. */
final class RollingStock {
    record Part(double x0, double y0, double z0, double x1, double y1, double z1, int color) {
        Part {
            if (!(x0 < x1 && y0 < y1 && z0 < z1)) throw new IllegalArgumentException("Invalid car dimensions");
        }

        // Keep the shell, nose, stripe, large bogie pieces and contact shoe. Drop seats and small fittings.
        boolean distant() {
            if (y0 >= 4) return true;
            if (y0>=1.105 && y1<2.4 && x0>-1.51 && x1<1.51 && z0>-9.9 && z1<9.9) return false;
            if (x0 > -1.5 && x1 < 1.5 && y0 > 1 && y1 < 3.45 && z1 < 3) return false;
            double x = x1 - x0, y = y1 - y0, z = z1 - z0;
            return Math.max(x*y, Math.max(y*z, z*x)) >= .15;
        }
        Part orientSeat(int coach,int direction) {
            // The group underframe, armrests and aisle grab handles keep
            // their lateral locations. Fabric panels rotate on each cushion.
            if(direction>0 || !(Upholstery.fabric(this) || switch(color){
                case 0x565759,0x686a70,0xa5a6a3,0x494943,0x93918a -> true;
                default -> false;
            }))return this;
            double pivot=Seating.rowPivot(coach,(z0+z1)*.5)+Seating.swivelShift(coach)*.5;
            return new Part(x0,y0,2*pivot-z1,x1,y1,2*pivot-z0,color);
        }
    }

    record Mesh(Part[] near, Part[] middle, Part[] far,Upholstery.Seat[] seats,
                Part[] backwardNear,Part[] backwardMiddle,Upholstery.Seat[] backwardSeats) {
        Part[] near(int direction){return direction>0?near:backwardNear;}
        Part[] middle(int direction){return direction>0?middle:backwardMiddle;}
        Upholstery.Seat[] seats(int direction){return direction>0?seats:backwardSeats;}
    }
    record Variant(Mesh head, Mesh coach, Mesh pantograph) {
        Mesh car(int i) {
            return i == 0 || i == 7 ? head : i == 2 || i == 5 ? pantograph : coach;
        }
    }

    private final Map<String, Variant> variants = new HashMap<>();

    final Map<String,Mesh> kit = new HashMap<>();
    RollingStock() {
        load("models");
        load("fittings");
        if(!kit.keySet().containsAll(java.util.List.of("low","high","bay","gateL","gateR","doorL","doorR")))
            throw new IllegalStateException("Missing station parts");
    }
    private void load(String file) {
        read(file,(family,parts)->{
            Map<String,Mesh> cars=new HashMap<>();
            parts.forEach((name,boxes)->cars.put(name,mesh(boxes,family.equals("kit")?0:name.equals("head")?1:2)));
            if(family.equals("kit")){kit.putAll(cars);return;}
            variants.put(family,new Variant(cars.get("head"),cars.get("coach"),cars.get("pantograph")));
        });
        if (!variants.keySet().containsAll(java.util.List.of("A","B","C","D")))
            throw new IllegalStateException("Missing CRH380 variant");
    }

    // Shared decimal box reader. The dedicated server doesn't need to allocate
    // rendered seat meshes, material atlases or the per-distance draw lists.
    static void read(String file,java.util.function.BiConsumer<String,Map<String,ArrayList<Part>>> accept){
        var resource = RollingStock.class.getResourceAsStream("/assets/harmony380/"+file+".json");
        if (resource == null) throw new IllegalStateException("Missing train models");
        try (var in = new BufferedReader(new InputStreamReader(resource, StandardCharsets.UTF_8))) {
            StreamTokenizer s = new StreamTokenizer(in);
            expect(s, '{');
            do {
                String family = key(s);
                expect(s, '{');
                var cars = new HashMap<String,ArrayList<Part>>();
                do { cars.put(key(s), boxes(s)); } while (more(s, '}'));
                if (!family.equals("kit")&&!cars.keySet().containsAll(java.util.List.of("head", "coach", "pantograph")))
                    throw new IOException("Incomplete trainset " + family);
                accept.accept(family,cars);
            } while (more(s, '}'));
            expect(s, StreamTokenizer.TT_EOF);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read train models", e);
        }
    }

    Variant get(String name) { return variants.getOrDefault(name, variants.get("A")); }

    private static ArrayList<Part> boxes(StreamTokenizer s) throws IOException {
        expect(s, '[');
        ArrayList<Part> parts = new ArrayList<>();
        do {
            expect(s, '[');
            double x0 = number(s), y0 = number(s), z0 = number(s);
            double x1 = number(s), y1 = number(s), z1 = number(s);
            expect(s, '"');
            int rgb = Integer.parseInt(s.sval, 16);
            expect(s, ']');
            parts.add(new Part(x0, y0, z0, x1, y1, z1, rgb));
        } while (more(s, ']'));
        return parts;
    }

    private static Mesh mesh(ArrayList<Part> parts,int coach) {
        Part[] near=parts.stream().filter(p->!Upholstery.fabric(p)).toArray(Part[]::new);
        Part[] middle=parts.stream().filter(p->p.distant()||p.y0()>=2.85||p.x1()-p.x0()>.42
                    ||p.y1()-p.y0()>.45||Upholstery.fabric(p)).toArray(Part[]::new);
        var seats=Upholstery.panels(parts);
        return new Mesh(near,middle,parts.stream().filter(Part::distant).toArray(Part[]::new),seats,
                coach==0?near:orient(near,coach),coach==0?middle:orient(middle,coach),
                coach==0?seats:java.util.Arrays.stream(seats).map(s->s.turn(Seating.swivelShift(coach))).toArray(Upholstery.Seat[]::new));
    }
    private static Part[] orient(Part[] parts,int coach){
        return java.util.Arrays.stream(parts).map(p->p.orientSeat(coach,-1)).toArray(Part[]::new);
    }

    private static String key(StreamTokenizer s) throws IOException {
        expect(s, '"');
        String key = s.sval;
        expect(s, ':');
        return key;
    }

    private static double number(StreamTokenizer s) throws IOException {
        expect(s, StreamTokenizer.TT_NUMBER);
        double d = s.nval;
        expect(s, ',');
        return d;
    }

    private static boolean more(StreamTokenizer s, int end) throws IOException {
        if (s.nextToken() == end) return false;
        if (s.ttype != ',') throw new IOException("Expected a comma at " + s);
        return true;
    }

    private static void expect(StreamTokenizer s, int token) throws IOException {
        if (s.nextToken() != token) throw new IOException("Malformed train model at " + s);
    }
}
