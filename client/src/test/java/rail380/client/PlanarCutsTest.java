package rail380.client;

import java.util.*;
import rail380.app.Terminal;
import rail380.client.SurfaceUnion.Rect;

public final class PlanarCutsTest {
    private static void require(boolean b,String s){if(!b)throw new AssertionError(s);}
    private static boolean has(Rect r,double x,double y){return x>r.l()&&x<r.r()&&y>r.b()&&y<r.t();}
    private static boolean higher(PlanarCuts.Face a,PlanarCuts.Face b){
        int n=Double.compare(a.rect().area(),b.rect().area());
        return n<0||n==0&&a.owner()>b.owner();
    }
    private static int group(List<PlanarCuts.Face> f,boolean[][] sets,int width){
        var solver=new PlanarCuts(f.size(),f);
        int count=0;
        for(boolean[] live:sets){
            var results=new Rect[f.size()][];
            for(int i=0;i<f.size();i++)if(live[i]){
                var face=f.get(i);
                Rect[] v=solver.visible(face.key(),face.rect(),live);
                results[i]=v==null?new Rect[]{face.rect()}:v;
            }
            for(int s=0;s<=5;s++)for(double p:new double[]{0,.000001}){
                int side=s;
                var part=f.stream().filter(q->q.side()==side&&q.plane()==p).toList();
                if(part.isEmpty())continue;
                for(int y=0;y<width;y++)for(int x=0;x<width;x++){
                    double u=x+.5,v=y+.5;
                    PlanarCuts.Face owner=null;int actual=-1;
                    for(var q:part){
                        int i=q.owner();if(!live[i])continue;
                        if(has(q.rect(),u,v)&&(owner==null||higher(q,owner)))owner=q;
                        for(Rect r:results[i])if(has(r,u,v)){
                            require(actual==-1,"Duplicate optical layer at "+u+","+v);actual=i;
                        }
                    }
                    require(actual==(owner==null?-1:owner.owner()),"hole, changed coverage, or wrong owner");
                    count++;
                }
            }
        }
        return count;
    }
    public static void main(String[] args){
        final int width=9;
        int samples=0;
        var rng=new SplittableRandom(20261217);
        for(int rep=0;rep<218;rep++){
            List<PlanarCuts.Face> faces=new ArrayList<>();
            int n=4+rng.nextInt(24);
            for(int i=0;i<n;i++){
                int u=rng.nextInt(width-1),v=rng.nextInt(width-1);
                var r=new Rect(u,v,rng.nextInt(u+1,width+1),rng.nextInt(v+1,width+1));
                faces.add(new PlanarCuts.Face(i,i,rng.nextInt(4),rng.nextBoolean()?0:.000001,r));
            }
            boolean[][] sets=new boolean[25][n];
            Arrays.fill(sets[0],true);
            for(int i=1;i<sets.length;i++)for(int j=0;j<n;j++)sets[i][j]=rng.nextBoolean();
            samples+=group(faces,sets,width);
        }
        // More than 64 blockers, all full overlaps. An overflowed mask
        // or reused cache must never suppress a distant-only base layer.
        List<PlanarCuts.Face> faces=new ArrayList<>();
        for(int i=0;i<76;i++)faces.add(new PlanarCuts.Face(i,i,2,0,new Rect(0,0,8,8)));
        boolean[][] sets=new boolean[6][76];
        Arrays.fill(sets[0],true);sets[1][0]=true;sets[2][71]=true;sets[3][2]=true;
        sets[3][69]=true;Arrays.fill(sets[4],true);sets[5][0]=true;
        samples+=group(faces,sets,width);
        int[] expectedNewWindows={0,28,28};
        for(int st=0;st<3;st++){
            var t=Terminal.at(st,true);
            var s=new TerminalSkin(t);
            long pass=Arrays.stream(t.glazing).filter(p->(p.rgb()&Terminal.VIEW)!=0).count();
            require(pass==expectedNewWindows[st],"unexpected windows");
            require(Arrays.stream(t.pieces).noneMatch(p->(p.rgb()&Terminal.VIEW)!=0),"visual-only part entered physics");
            require(s.pairs()>5000&&s.glass.pairs()>=8,"real assets missing expected coplanar proofs");
            System.out.printf(Locale.ROOT,"TERMINAL %d authored physics %d, opaque conflicts %d, glass overlaps %d, sight panes %d%n",
                    st,t.pieces.length,s.pairs(),s.glass.pairs(),pass);
        }
        System.out.println("PLANAR PASS "+samples+" union/ownership samples, back-face exclusion, separated planes, changing LOD subsets, 76-layer witness");
    }
}
