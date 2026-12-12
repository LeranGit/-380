package rail380.client;

import rail380.client.RailRenderer.Frame;
import rail380.geometry.Route;
import rail380.geometry.Route.Pose;

/** Pure CPU side of the world renderer. No block lookup, entity creation or chunk tickets. */
final class RailScene {
    interface Output {
        boolean visible(double x, double y, double z, double radius, double below);
        void vertex(float x, float y, float z, int argb);
    }

    private static final int SPAN = 32;
    private static final double RANGE = 288;
    private final RollingStock stock = new RollingStock();
    private Route active;
    private Section[] sections;
    private double eyeX, eyeY, eyeZ;
    private Output out;

    void clear() {
        active = null;
        sections = null;
    }

    void draw(Frame frame, double eyeX, double eyeY, double eyeZ, boolean firstPerson, Output output) {
        if (active != frame.route()) {
            active = frame.route();
            sections = new Section[(int)Math.ceil(active.length()/SPAN)];
            for (int i=0; i<sections.length; i++) {
                double s = i * SPAN;
                double end = Math.min(active.length(), s + SPAN);
                sections[i] = new Section(i, s, end, active.at((s+end)*.5));
            }
        }
        this.eyeX = eyeX;
        this.eyeY = eyeY;
        this.eyeZ = eyeZ;
        out = output;
        try {
            for (Section section : sections) section.draw();
            train(frame, firstPerson);
        } finally {
            out = null; // Do not retain a frame's render context.
        }
    }

    /** Invert the actual camera's seat pose, rather than moving a train independently under the rider. */
    static double alignNose(Frame frame, double x, double y, double z) {
        int travel = frame.reverse() ? -1 : 1;
        int heading = frame.rearSeat() ? -travel : travel;
        double offset = travel * (frame.rearSeat() ? 191.25 : 12.75);
        double s = frame.nose();
        for (int j=0; j<3; j++) {
            Basis b = new Basis(frame.route().car(s-offset, 17.5), false);
            // The passenger eye at local (0, 2.55, 4.4) has zero displacement along the
            // car's axis from its height. This remains so on a grade or when crouching.
            double correction = b.forward(x-b.x, y-b.y, z-b.z) - heading * 4.4;
            if (Math.abs(correction) > 128) return frame.nose(); // stale ride flag / detached camera
            double next = Math.clamp(s + correction, travel > 0 ? 204 : 0,
                    frame.route().length() - (travel > 0 ? 0 : 204));
            if (Math.abs(next-s) < .0001) break;
            s = next;
        }
        return s;
    }

    private void train(Frame frame, boolean firstPerson) {
        double nose = frame.inCab() && firstPerson ? alignNose(frame, eyeX, eyeY, eyeZ) : frame.nose();
        var train = stock.get(frame.variant());
        int travel = frame.reverse() ? -1 : 1;
        for (int i=0; i<8; i++) {
            double s = nose - travel * (12.75 + i * 25.5);
            Pose p = active.car(s, 17.5);
            double d2 = distanceSquared(p);
            if (d2 > RANGE*RANGE || !out.visible(p.x(), p.y(), p.z(), 15, 15)) continue;
            // Keep physical pantograph orientation and carriages unchanged across reversal.
            Basis body = new Basis(p, frame.reverse() ^ (i >= 4));
            local(body);
            var mesh = train.car(i);
            for (var part : d2 < 104*104 ? mesh.near() : mesh.far()) {
                int color = part.color();
                if (i == 7 && color == 0xfff6b8) color = 0xec3930;
                box(part.x0(), part.y0(), part.z0(), part.x1(), part.y1(), part.z1(), color);
            }
            // Flexible-looking dark bellows fill the 40 cm coupler gaps.
            if (i < 7) {
                local(new Basis(active.at(s - travel * 12.75), false));
                box(-1.21, .88, -.39, 1.21, 3.22, .39, 0x303945);
            }
        }
    }

    private double distanceSquared(Pose p) {
        double x=p.x()-eyeX, y=p.y()-eyeY, z=p.z()-eyeZ;
        return x*x + y*y + z*z;
    }

    /** Cache only sections near the camera. Far sections keep a single midpoint. */
    private final class Section {
        final int index;
        final double start, end;
        final Pose mid;
        Basis[] samples;
        Section(int index, double start, double end, Pose mid) {
            this.index=index; this.start=start; this.end=end; this.mid=mid;
        }

        void draw() {
            double d2 = distanceSquared(mid);
            if (d2 > RANGE*RANGE) {
                if (samples != null && d2 > 384*384) samples = null;
                return;
            }
            if (!out.visible(mid.x(), mid.y(), mid.z(), 25, 100)) return;
            int count = (int)Math.ceil(end-start);
            if (samples == null) {
                samples = new Basis[count+1];
                for (int k=0; k<=count; k++) samples[k] = new Basis(active.at(Math.min(start+k, end)), false);
            }
            boolean near = d2 < 112*112;
            boolean station = midDistance() < 224;
            // Continuous sections share exact endpoints. Avoid gaps even on a compound curve.
            for (int j=0; j<count; j+=4) {
                Basis a=samples[j], b=samples[Math.min(j+4, count)];
                beam(a, b, -2.70, -1.35,  2.70, -.34, 0xb4bec3);
                beam(a, b, -1.64,  -.34,  1.64, -.23, 0x747f85);
                beam(a, b, -2.66,  -.34, -2.47,  .48, 0xced6d6);
                beam(a, b,  -.79,  -.13,  -.68,  .00, 0xb8c4cd);
                beam(a, b,   .68,  -.13,   .79,  .00, 0xb8c4cd);
                beam(a, b, -.022,  5.582, .022, 5.63, 0x4b4e53);
                if (station) {
                    beam(a,b, 1.97, -1.33, 6.96, 1.07, 0xcececa);
                    beam(a,b, 2.49,  1.07, 2.68, 1.09, 0xf1bb38);
                    beam(a,b, 6.73,  1.07, 6.94, 1.89, 0x7a8fa7);
                } else {
                    beam(a,b, 2.47, -.34, 2.66, .48, 0xced6d6);
                }
            }
            if (start == 0 || end == active.length()) {
                local(samples[start == 0 ? 0 : count]);
                box(-2.7,-1.35,-.06,2.7,-.34,.06,0xb4bec3);
            }
            if (station) {
                if (index == 0 || sections[index-1].midDistance() >= 224) {
                    local(samples[0]);
                    box(1.97,-1.33,-.04,6.96,1.069,.04,0xb1b6b8);
                }
                if (index+1 == sections.length || sections[index+1].midDistance() >= 224) {
                    local(samples[count]);
                    box(1.97,-1.33,-.04,6.96,1.069,.04,0xb1b6b8);
                }
            }
            if (near) {
                for (int j=0; j<count; j++) {
                    local(samples[j]);
                    box(-1.28,-.23,-.12,1.28,-.13,.12,0xa7adb1);
                }
            }
            // Pier, catenary mast, insulator and cantilever. Fixed to the world, not the train.
            local(new Basis(mid, false, true));
            box(-1.88,-2.08,-1.43, 1.88,-1.22,1.43,0x8996a0);
            box(-1.19,-80,-1.1,1.19,-2.08,1.1,0xa4aeb6);
            box(-2.43,-.36,-.13,-2.17,6.82,.13,0x657786);
            box(-2.31,6.18,-.09,.39,6.34,.09,0x53636c);
            box(-.07,5.61,-.08,.07,6.19,.08,0x475868);
            if (near) {
                box(-2.16,6.11,-.135,-1.84,6.39,.135,0x875046);
                box(-2.53,-.34,-.33,-2.06,.37,.33,0x818a95);
                if (index % 4 == 0) {
                    box(-2.15,1.8,-.19,-2.08,2.55,.19,0xeaecca);
                    box(-2.08,2.10,-.19,-2.06,2.28,.19,0x316295);
                }
            }
            if (station) {
                box(5.93,1.07,-.23,6.29,5.06,.23,0x7d929f);
                box(2.26,4.92,-1.18,6.7,5.24,1.18,0xe6ebef);
                box(2.26,4.89,-1.25,6.7,5.03,-1.18,0x225b91);
            }
        }

        private double midDistance() {
            double s = (start+end) * .5;
            return Math.min(s, active.length() - s);
        }
    }

    /** Orthonormal car basis. Reversing flips side and front together, keeping up unchanged. */
    private static final class Basis {
        final double x,y,z, rx,rz, ux,uy,uz, fx,fy,fz;
        Basis(Pose p, boolean reverse) { this(p, reverse, false); }
        Basis(Pose p, boolean reverse, boolean upright) {
            x=p.x(); y=p.y(); z=p.z();
            double a=Math.toRadians(p.yaw()), b=upright ? 0 : Math.toRadians(p.pitch());
            double c=Math.cos(a), s=Math.sin(a), t=Math.sin(b), h=Math.cos(b);
            int sign=reverse ? -1 : 1;
            rx=c*sign; rz=s*sign;
            ux=-s*t; uy=h; uz=c*t;
            fx=-s*h*sign; fy=-t*sign; fz=c*h*sign;
        }
        double forward(double x, double y, double z) { return fx*x + fy*y + fz*z; }
    }

    private Basis basis;
    private double cameraX, cameraY, cameraZ;

    private void local(Basis b) {
        basis = b;
        double x=eyeX-b.x, y=eyeY-b.y, z=eyeZ-b.z;
        cameraX=b.rx*x + b.rz*z;
        cameraY=b.ux*x + b.uy*y + b.uz*z;
        cameraZ=b.forward(x,y,z);
    }

    /** Emit only sides facing the eye. Use doubles until the camera translation has cancelled. */
    private void box(double x,double y,double z,double X,double Y,double Z,int rgb) {
        if (cameraX < x) {
            int c=shade(rgb, .81);
            point(x,y,z,c); point(x,y,Z,c); point(x,Y,Z,c); point(x,Y,z,c);
        } else if (cameraX > X) {
            int c=shade(rgb, .89);
            point(X,y,Z,c); point(X,y,z,c); point(X,Y,z,c); point(X,Y,Z,c);
        }
        if (cameraY < y) {
            int c=shade(rgb, .55);
            point(x,y,z,c); point(X,y,z,c); point(X,y,Z,c); point(x,y,Z,c);
        } else if (cameraY > Y) {
            int c=0xff000000 | rgb;
            point(x,Y,Z,c); point(X,Y,Z,c); point(X,Y,z,c); point(x,Y,z,c);
        }
        if (cameraZ < z) {
            int c=shade(rgb, .71);
            point(X,y,z,c); point(x,y,z,c); point(x,Y,z,c); point(X,Y,z,c);
        } else if (cameraZ > Z) {
            int c=shade(rgb, .91);
            point(x,y,Z,c); point(X,y,Z,c); point(X,Y,Z,c); point(x,Y,Z,c);
        }
    }

    private static int shade(int color, double multiplier) {
        return 0xff000000 | ((int)((color>>16 & 255)*multiplier)<<16)
                | ((int)((color>>8 & 255)*multiplier)<<8) | (int)((color & 255)*multiplier);
    }

    private void point(double x,double y,double z,int c) {
        Basis b=basis;
        out.vertex((float)((b.x-eyeX) + b.rx*x + b.ux*y + b.fx*z),
                   (float)((b.y-eyeY) + b.uy*y + b.fy*z),
                   (float)((b.z-eyeZ) + b.rz*x + b.uz*y + b.fz*z), c);
    }

    /** Four longitudinal faces of a variable-orientation beam between two cross sections. */
    private void beam(Basis a,Basis b,double x,double y,double X,double Y,int rgb) {
        int c=0xff000000 | rgb;
        edge(a,x,Y,c); edge(b,x,Y,c); edge(b,X,Y,c); edge(a,X,Y,c);
        c=shade(rgb,.54);
        edge(a,X,y,c); edge(b,X,y,c); edge(b,x,y,c); edge(a,x,y,c);
        c=shade(rgb,.80);
        edge(a,x,y,c); edge(b,x,y,c); edge(b,x,Y,c); edge(a,x,Y,c);
        c=shade(rgb,.87);
        edge(a,X,Y,c); edge(b,X,Y,c); edge(b,X,y,c); edge(a,X,y,c);
    }
    private void edge(Basis b,double x,double y,int c) {
        out.vertex((float)((b.x-eyeX)+b.rx*x+b.ux*y),
                   (float)((b.y-eyeY)+b.uy*y),
                   (float)((b.z-eyeZ)+b.rz*x+b.uz*y), c);
    }
}
