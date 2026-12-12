// Compare each script tick to the compiled Java jar. Then run the pack against a bounded test dimension.
import assert from 'node:assert/strict';
import { readFileSync, readdirSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { execFileSync } from 'node:child_process';
import { sample,pose,duration,length } from '../BP/scripts/motion.js';
import { timetable } from '../BP/scripts/timetable.js';
process.chdir(fileURLToPath(new URL('../../',import.meta.url)));
const jar='build/verified/'+readdirSync('build/verified').find(x=>x.endsWith('.jar'));
const data=execFileSync('java',['-Xmx256m','-cp',jar,'bedrock/tools/Reference.java'],{maxBuffer:4e6});
let i=0,peak=0,vmax=0,position=0,angle=0,ticks=0;
const read=()=>{const v=data.readDoubleBE(i);i+=8;return v};
for(const mode of ['demo','curve','real'])for(const rev of [false,true]){
    const end=data.readInt32BE(i);i+=4;assert.equal(duration(mode,rev),end);
    for(let j=0;j<=end;j++){
        const now=sample(mode,rev,j),p=pose(mode,now.nose);
        peak=Math.max(peak,Math.abs(read()-now.nose));
        vmax=Math.max(vmax,Math.abs(read()-now.kmh));
        position=Math.max(position,Math.hypot(read()-p.x,read()-p.z));
        angle=Math.max(angle,Math.abs(read()-p.yaw));ticks++;
    }
}
console.log('Java vs Bedrock',{ticks,metres:peak,speedKmh:vmax,xyz:position,degrees:angle});
assert(i===data.length&&peak<.001&&vmax<.01&&position<.001&&angle<.001);

let tick,command,load,persist,dataReady=true,entities=new Set(),spawnCount=0,peakCount=0,maxSpawn=0;
let id=0;
class Player {
    id='guest';location={x:25,y:100,z:-400};dimension;last='';status='';
    onScreenDisplay={setActionBar:s=>this.status=s};
    getGameMode(){return 'Creative';}
    getRotation(){return {x:0,y:0};} setRotation(v){}
    isValid=true;sendMessage(s){this.last=s;}
}
const user=new Player();
class Entity {
    id=++id;isValid=true;riders=[];
    constructor(kind,p){this.typeId=kind;this.location=p;entities.add(this);spawnCount++;}
    setRotation(r){this.rotation=r;}
    getComponent(type){return type==='minecraft:rideable'?this:undefined;}
    getRiders(){return this.riders;}
    addRider(p){this.riders=[p];p.location=this.location;return true;}
    ejectRider(){this.riders=[];}
    tryTeleport(pos,opts){
        assert(dataReady);this.location=pos;this.rotation=opts.rotation;
        for(const p of this.riders)p.location=pos;
        return true;
    }
    remove(){this.isValid=false;entities.delete(this);}
}
const dim={id:'minecraft:overworld',getBlock:()=>dataReady?{}:undefined,
    getEntities:()=>[...entities],getPlayers:()=>[user],spawnEntity:(t,p)=>new Entity(t,p)};
user.dimension=dim;
const world={afterEvents:{worldLoad:{subscribe:f=>load=f}},getDimension:()=>dim,
    getDynamicProperty:()=>persist,setDynamicProperty:(_,s)=>persist=s};
const system={afterEvents:{scriptEventReceive:{subscribe:f=>command=f}},runInterval:f=>tick=f,run:f=>f()};
const source=readFileSync('bedrock/BP/scripts/main.js','utf8').replace(/^import .*;$/gm,'');
const start=()=>{new Function('world','system','Player','GameMode','sample','pose','duration','length',
    source+'\nreturn true;')(world,system,Player,{Creative:'Creative'},sample,pose,duration,length);load();};
const cmd=message=>command({id:'h380:train',sourceEntity:user,message});
function advance(n){
    for(let k=0;k<n;k++){
        spawnCount=0;tick();maxSpawn=Math.max(maxSpawn,spawnCount);
        peakCount=Math.max(peakCount,entities.size);
        assert(entities.size<=38&&spawnCount<=3);
    }
}
for(const type of ['a','b','c','d']){
    user.location={x:25,y:100,z:-400};start();cmd('try '+type);advance(75);
    assert([...entities].some(e=>e.typeId==='h380:'+type+'_head'&&e.riders.length===1));
    const a={...user.location};dataReady=false;advance(19);
    assert.deepEqual(a,user.location);assert.match(user.status,/等待区块/);dataReady=true;
    cmd('pause');advance(10);assert.deepEqual(a,user.location);
    cmd('go');advance(duration('demo',false)-75);const b={...user.location};
    assert(Math.abs(b.z-7600)<.01);
    advance(300);assert.deepEqual(b,user.location);
    advance(duration('demo',true));assert(Math.abs(user.location.z+400)<.01);
    cmd('leave');advance(4);cmd('clear');assert.equal(entities.size,0);assert.equal(persist,undefined);
}
for(const mode of Object.keys(timetable)){
    start();cmd(mode+' a');cmd('go');advance(111);start();advance(5);cmd('status');assert.match(user.last,/暂停/);
    cmd('clear');assert.equal(entities.size,0);
}
console.log('Mock pack lifecycle PASS',{peakCount,maxSpawn});
