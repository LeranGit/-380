import assert from 'node:assert/strict';
import { StationCollision,boxesAlong,sweep } from '../BP/scripts/station-collision.js';
import { stationShapes } from '../BP/scripts/station-shapes.js';
import { execFileSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';

execFileSync('python3',['-B',fileURLToPath(new URL('./station_shapes.py',import.meta.url)),'--check']);
const lifts=[{side:1,level:0,door:0},{side:-1,level:0,door:0}];
function move(from,to,doors=[0,0],station=1){
    return sweep(from,to,boxesAlong(from,to,station,doors,lifts)).point;
}
const near=(a,b,tolerance=.006)=>assert(Math.abs(a-b)<tolerance,a+' vs '+b);
let leaves=0;
for(let st=0;st<3;st++)for(let lane=0;lane<2;lane++)for(let j=0;j<8;j++)
    for(const direction of [-1,1]){
        if(!j&&direction<0||j===7&&direction>0)continue;
        const x=-15*lane,side=lane?-1:1,z=side*((j-3.5)*25.5+direction*11.18);
        const start=[x+side*3,1.15,z],target=[x+side*.9,1.15,z];
        const open=[0,0];open[lane]=1;
        assert((move(start,target,[0,0],st)[0]-x)*side>2,'closed gate');
        near(move(start,target,open,st)[0],target[0]);
        open.reverse();
        assert((move(start,target,open,st)[0]-x)*side>2,'wrong track');
        leaves++;
    }
assert.equal(leaves,84);
console.log('Bedrock all 84 platform openings, closed / open / opposite train PASS');

for(const l of lifts){
    const z=l.side*5.5;
    for(const level of [0,1]){
        const y=1.11+level*7.5;
        const hall=[46,y,z],cab=[43,y,z];
        l.level=level;l.door=0;
        assert(move(hall,cab)[0]>45);
        l.door=1;
        near(move(hall,cab)[0],43);
        l.level=1-level;
        assert(move(hall,cab)[0]>45);
    }
    l.level=0;l.door=0;
}
assert(move([21,1.11,16],[17,1.11,16])[0]>18.5); // curtain wall
assert(move([5,1.11,6.375],[7,1.11,6.375])[0]<5.9); // platform pillar
assert(move([27,1.11,11],[30,1.11,11])[0]<29); // seat and backrest
assert(move([0,-4.39,-20],[0,-4.39,-25])[2]>-23); // backlit advertisement
assert(move([42,35,0],[42,-1,0])[1]>20); // station roof
near(move([8,20,1],[8,-4,1])[1],13.74); // overpass roof
near(move([18,8.61,0],[-12,8.61,0])[0],-12);
near(move([74,1.11,0],[64,1.11,0])[0],64);
near(move([0,1,2048],[0,-2,2048])[1],-.315);
near(move([.754,1,2048],[.754,-2,2048])[1],0);
near(move([0,7,2048],[0,0,2048])[1],5.635); // contact wire
near(move([-2.35,2,2058],[-2.35,2,2067])[2],2061.62); // support mast
near(move([-2,-.7,2048],[-5,-.7,2048])[0],-2.19); // parapet
near(move([0,-6,2059],[0,-6,2065])[2],2060.72); // pier
console.log('Bedrock hull, furniture, tunnel advertisements, both lifts, contact wire and bridge PASS',
    {boxes:stationShapes.body.length/18,tiles:Object.keys(stationShapes.grid).length});

function actor(x,y,z,yaw=0,station=1){
    const c=Math.round(Math.cos(yaw*Math.PI/180)),s=Math.round(Math.sin(yaw*Math.PI/180));
    const center=(station-1)*70000;
    const scene=new StationCollision(),line={x:21,y:63.89,z:-36,yaw};
    function world(x,y,z){
        return {x:line.x+x*c-(z+center)*s,y:line.y+7+y,z:line.z+x*s+(z+center)*c};
    }
    const p={id:'a',isValid:true,location:world(x,y,z),getGameMode:()=>'Creative',
        tryTeleport(v,opts){assert(opts.checkForBlocks);this.location=v;return true;}};
    return {p,world,step(){
        scene.tick(line,[p],()=>false,()=>[0,0],lifts,()=>false,()=>false);
        const {x,y,z}=p.location;
        return [(x-line.x)*c+(z-line.z)*s,y-line.y-7,(z-line.z)*c-(x-line.x)*s-center];
    }};
}
for(const yaw of [0,90,180,-90])for(const st of [0,1,2]){
    const a=actor(21,1.11,16,yaw,st);
    a.step();a.p.location=a.world(17,1.11,16);
    near(a.step()[0],18.65);
}
for(const sign of [1,-1])for(const [x,y,z,Y,Z] of [[54.3,1.11,16.6,8.61,34],[89.4,-4.39,28.9,1.11,41.9]]){
    const a=actor(x,y,z*sign);
    let result;
    for(let tick=0;tick<290;tick++){
        a.p.location.y-=.079;
        result=a.step();
    }
    near(result[1],Y,.06);
    assert(result[2]*sign>Z);
}
for(const [x,y,z,to,Y] of [[50,1.11,17,34,8.61],[-21,1.11,20,3,8.61],[12.5,-4.39,-16,-5,1.11]]){
    const a=actor(x,y,z);
    let result;
    for(let i=0;i<Math.abs(to-z)*10;i++){
        a.p.location.z+=Math.sign(to-z)*.1;a.p.location.y-=.079;result=a.step();
    }
    near(result[2],to,.1);near(result[1],Y,.06);
}
for(const l of lifts){
    const a=actor(43,1.112,l.side*5.5);
    a.step();
    for(const sign of [1,-1])for(let i=1;i<=60;i++){
        l.level=sign===1?i/60:1-i/60;
        a.p.location.y-=.079;
        near(a.step()[1],1.112+l.level*7.5);
    }
}
console.log('Bedrock four headings × three sites, four moving escalators, three stairways and 240 lift frames PASS');
