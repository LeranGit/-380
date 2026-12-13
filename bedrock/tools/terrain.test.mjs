// Exercise the production construction queue without a running Bedrock client.
import assert from 'node:assert/strict';
import { MinecraftBlockTypes } from '@minecraft/vanilla-data';
import { Terrain } from '../BP/scripts/terrain.js';

const blockTypes=new Set(Object.values(MinecraftBlockTypes));
const AIR='minecraft:air',STONE='minecraft:stone';
const key=({x,y,z})=>x+','+y+','+z;
export class BlockWorld {
    constructor(base=()=>AIR){
        this.base=base;
        this.changed=new Map();
        this.reads=this.writes=0;
        this.loaded=()=>true;
        this.invalid=[];
    }
    at(p){return this.changed.get(key(p))??this.base(p);}
    getBlock(p){
        this.reads++;
        if(![p.x,p.y,p.z].every(Number.isInteger)||p.y< -64||p.y>=320)this.invalid.push(p);
        if(!this.loaded(p))return;
        const dim=this,location={...p};
        return {
            location,
            get typeId(){return dim.at(location);},
            get isAir(){return this.typeId===AIR;},
            setType(id){
                if(!dim.loaded(location)||!blockTypes.has(id))dim.invalid.push({location,id});
                dim.writes++;dim.changed.set(key(location),id);
            }
        };
    }
}

const setup={mode:'shuttle',works:true,x:0,z:0,y:63.89,yaw:0};
const point=(x,y,z)=>({x,y,z});
function tick(t,locations,n=120){
    const players=locations.map(location=>({location}));
    for(let k=0;k<n;k++)t.tick(players);
}

// Use cell centres, including at negative coordinates. Turning a line by 180°
// mirrors cell [0,1] to [-1,0].
for(const [yaw,c,s] of [[0,1,0],[90,0,1],[180,-1,0],[-90,0,-1]]){
    const line={...setup,x:-32,z:16,yaw};
    const cell=(x,y,z)=>point(line.x+Math.floor((x+.5)*c-(z+.5)*s),y,
        line.z+Math.floor((x+.5)*s+(z+.5)*c));
    const dim=new BlockWorld(p=>{
        if(p.y<=64)return STONE;
        const z=Math.floor(-(p.x+.5-line.x)*s+(p.z+.5-line.z)*c);
        return z>=2039&&z<2057&&p.y<=100?STONE:AIR;
    });
    const t=new Terrain(dim,line);
    const tracks=[0,-15];
    tick(t,tracks.map(x=>cell(x,71,2048)));
    const at=(x,y,z)=>dim.at(cell(x,y,z));
    for(const x of tracks){
        for(let z=2028;z<2068;z++){
            for(let dx=-3;dx<3;dx++)assert.equal(at(x+dx,69,z),'minecraft:smooth_stone',`deck ${yaw}° x=${x+dx} z=${z}`);
            for(let dx=-1;dx<=0;dx++)assert.equal(at(x+dx,70,z),'minecraft:smooth_stone_slab');
            for(let dx=-2;dx<=1;dx++)for(let y=71;y<=77;y++)
                assert.equal(at(x+dx,y,z),AIR,`clearance ${yaw}° x=${x+dx} y=${y} z=${z}`);
            if(z>=2040&&z<=2055){
                for(const dx of [-4,3])assert(![AIR,STONE].includes(at(x+dx,73,z)),'missing tunnel wall');
                assert(![AIR,STONE].includes(at(x,79,z)),'missing tunnel roof');
                assert.equal(at(x,80,z),STONE,'unnecessary surface clearing');
            }
        }
    }
    const changed=dim.writes;
    tick(new Terrain(dim,line),tracks.map(x=>cell(x,71,2048)));
    assert.equal(dim.writes,changed,'reloading rewrote completed tunnel or bridge');
    assert.equal(at(-8,74,2048),STONE,'rock between bores removed');
    assert.equal(at(0,75,2028),AIR,'open bridge covered');
    assert.deepEqual(dim.invalid,[]);
}
console.log('Bedrock both tracks × four headings, 320 m of continuous deck, two tunnel mouths and intact overburden PASS');

// A missing chunk on one side of a bore must not leave a partial cut.
// The same slice is retried automatically once the chunk returns.
{
    const dim=new BlockWorld(()=>STONE),t=new Terrain(dim,setup);
    const p=point(0,71,2048);
    dim.loaded=({x})=>x>=0;
    tick(t,[p],25);
    assert(!t.ready(p));
    assert.equal(dim.at(p),STONE);
    assert.equal(dim.at(point(0,69,2048)),STONE);
    dim.loaded=()=>true;
    tick(t,[p]);
    assert(t.ready(p));
    assert.equal(dim.at(p),AIR);
    assert.deepEqual(dim.invalid,[]);
}
{
    const protectedBlocks=['minecraft:chest','minecraft:oak_planks','minecraft:bedrock','example:machine'];
    const dim=new BlockWorld(({x,y,z})=>x===1&&y===73?protectedBlocks[z-2048]??STONE:STONE);
    const t=new Terrain(dim,setup);
    tick(t,[point(0,71,2048)]);
    for(const [i,id] of protectedBlocks.entries()){
        const z=2048+i;
        assert(!t.ready(point(0,71,z)));
        assert.equal(dim.at(point(1,73,z)),id);
        assert.equal(dim.at(point(0,71,z)),STONE,'partial excavation of a protected slice');
        assert.equal(dim.at(point(0,69,z)),STONE,'partial deck under a protected slice');
    }
    assert.equal(dim.at(point(0,71,2047)),AIR,'neighbouring slice blocked');
    assert.deepEqual(dim.invalid,[]);
}
console.log('Bedrock unloaded half-section, automatic retry and four protected block types PASS');

// Station platforms, guide landing and station track centres have distinct heights.
{
    const dim=new BlockWorld(()=>STONE),t=new Terrain(dim,setup);
    for(const dz of [-70000,0,70000]){
        const passengers=[[75,3],[4,1],[-18,-2]];
        tick(t,passengers.map(([x,z])=>point(x,72,dz+z)));
        for(const [x,z] of passengers){
            assert.equal(dim.at(point(x,71,dz+z)),'minecraft:smooth_stone');
            for(const y of [72,73])assert.equal(dim.at(point(x,y,dz+z)),AIR);
        }
        for(const x of [0,-15]){
            assert.equal(dim.at(point(x,70,dz)),'minecraft:smooth_stone_slab');
            for(let y=71;y<=77;y++)assert.equal(dim.at(point(x,y,dz)),AIR);
        }
    }
    assert.deepEqual(dim.invalid,[]);
}
console.log('Bedrock station track, platform and ticket desk clearance at all three stations PASS');

// A 354 m support is larger than one tick's budget. Both halves of both
// piers must reach the bedrock without crossing the build-height limit.
{
    const dim=new BlockWorld(({y})=>y===-64?'minecraft:bedrock':AIR);
    const t=new Terrain(dim,{...setup,y:285.89});
    tick(t,[],5);
    tick(t,[point(1024,293,2062)],5);
    assert.equal(dim.reads,0,'off-route or absent players triggered block reads');
    const player={location:point(0,293,2062)};
    for(let n=0;n<120;n++){
        const writes=dim.writes,reads=dim.reads;
        t.tick([player]);
        assert(dim.writes-writes<=560&&dim.reads-reads<=2000,'background construction budget exceeded');
    }
    for(const x of [-16,-15,-1,0])for(const z of [2061,2062]){
        assert.equal(dim.at(point(x,-64,z)),'minecraft:bedrock');
        for(let y=-63;y<=290;y++)assert.equal(dim.at(point(x,y,z)),'minecraft:smooth_stone',`pier ${x} ${y} ${z}`);
    }
    assert.deepEqual(dim.invalid,[]);
}
console.log('Bedrock 354 m deep valley, continuous 2 × 2 supports, idle queue and tick budget PASS');

// Both occupied trains are boring into solid rock at 350 km/h, moving
// away from one another. Prioritise the occupied tracks on each tick.
{
    const dim=new BlockWorld(()=>STONE),t=new Terrain(dim,setup);
    const riders=[{position:point(0,72,2000),lane:0,direction:1},
        {position:point(-15,72,-2000),lane:1,direction:-1}];
    const players=riders.map(r=>({location:r.position})),speed=350/3.6/20;
    for(let n=0;n<40;n++)t.tick(players,riders);
    for(let n=0;n<350;n++){
        const writes=dim.writes;
        t.tick(players,riders);
        for(const {position:p,direction} of riders){
            assert(t.clear(p,{...p,z:p.z+direction*(10+speed)}),`construction stalled at tick ${n}`);
            p.z+=direction*speed;
            const z=Math.floor(p.z);
            assert.equal(dim.at({...p,z}),AIR);
            assert.equal(dim.at({...p,y:70,z}),'minecraft:smooth_stone_slab');
        }
        assert(dim.writes-writes<=860,'occupied track construction budget exceeded');
    }
    assert.deepEqual(dim.invalid,[]);
}
console.log('Bedrock 350 ticks, two occupied tracks boring into solid rock at 350 km/h PASS');
