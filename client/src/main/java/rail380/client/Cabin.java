package rail380.client;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Local interior fittings shared by all four vehicle families. The water unit
 * uses the fixed positive end of a connection, independent of driving direction. */
final class Cabin {
    private Cabin(){}
    enum Side { NONE, NORTH, SOUTH, WEST, EAST, UP, DOWN }
    record Piece(double x,double y,double z,double X,double Y,double Z,
                 int rgb,Side side,float u,float v,float U,float V) {
        boolean facing(double ex,double ey,double ez){
            return switch(side){
                case NORTH -> ez<z;
                case SOUTH -> ez>Z;
                case WEST -> ex<x;
                case EAST -> ex>X;
                case UP -> ey>Y;
                case DOWN -> ey<y;
                case NONE -> false;
            };
        }
    }
    /** Frustum-test a short longitudinal section once, rather than every dial or label. */
    record Section(double x,double y,double z,double radius,Piece[] pieces){}
    static final Section[] HEAD,COACH,WATER,WASH,END;
    static final int CAPACITY;
    static {
        List<Piece> end=new ArrayList<>(),wash=new ArrayList<>(),head=new ArrayList<>(),coach=new ArrayList<>(),water=new ArrayList<>();
        try(var in=new BufferedReader(new InputStreamReader(Objects.requireNonNull(
                Cabin.class.getResourceAsStream("/assets/harmony380/cabin.txt")),StandardCharsets.UTF_8))){
            for(String row;(row=in.readLine())!=null;){
                row=row.strip();
                if(row.isEmpty()||row.startsWith("#"))continue;
                var s=row.split("\\s+");
                if(s.length!=13)throw new IOException("Invalid cabin box: "+row);
                var list=switch(s[0]){
                    case "head" -> head;
                    case "coach" -> coach;
                    case "water" -> water;
                    case "end" -> end;
                    case "wash" -> wash;
                    default -> throw new IOException("Unknown cabin group: "+s[0]);
                };
                double x=Double.parseDouble(s[1]),y=Double.parseDouble(s[2]),z=Double.parseDouble(s[3]);
                double X=Double.parseDouble(s[4]),Y=Double.parseDouble(s[5]),Z=Double.parseDouble(s[6]);
                Side side=Side.valueOf(s[8].toUpperCase(Locale.ROOT));
                int u=Integer.parseInt(s[9]),v=Integer.parseInt(s[10]);
                int U=u+Integer.parseInt(s[11]),V=v+Integer.parseInt(s[12]);
                if(!(x<X && y<Y && z<Z && x>=-2 && X<=2 && y>=0 && Y<=4 && z>=-12.75 && Z<=12.75)
                        || s[7].length()!=6 || side!=Side.NONE&&(u<0||v<0||U<=u||V<=v||U>1024||V>512))
                    throw new IOException("Cabin bounds: "+row);
                list.add(new Piece(x,y,z,X,Y,Z,Integer.parseInt(s[7],16),side,
                        u/1024f,v/512f,U/1024f,V/512f));
            }
        }catch(IOException e){throw new UncheckedIOException(e);}
        HEAD=group(head);COACH=group(coach);WATER=group(water);
        WASH=group(wash);END=group(end);
        CAPACITY=Math.max(Math.max(end.size(),wash.size()),Math.max(water.size(),Math.max(head.size(),coach.size())));
    }
    private static Section[] group(List<Piece> pieces){
        if(pieces.isEmpty())throw new IllegalArgumentException("Missing cabin parts");
        var bins=new TreeMap<Integer,List<Piece>>();
        for(Piece p:pieces)bins.computeIfAbsent((int)Math.floor((p.z+p.Z)/6),i->new ArrayList<>()).add(p);
        var sections=new ArrayList<Section>();
        for(var bin:bins.values()){
            double x=2,y=4,z=13,X=-2,Y=0,Z=-13;
            for(Piece p:bin){
                x=Math.min(x,p.x);y=Math.min(y,p.y);z=Math.min(z,p.z);
                X=Math.max(X,p.X);Y=Math.max(Y,p.Y);Z=Math.max(Z,p.Z);
            }
            double radius=.5*Math.sqrt((X-x)*(X-x)+(Y-y)*(Y-y)+(Z-z)*(Z-z));
            sections.add(new Section((x+X)*.5,(y+Y)*.5,(z+Z)*.5,radius,bin.toArray(Piece[]::new)));
        }
        return sections.toArray(Section[]::new);
    }
}
