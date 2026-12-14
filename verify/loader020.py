"""Additional 1.21.1 runtime matrix: Loader 0.20.0 and Fabric API 0.116.19."""
from concurrent.futures import ThreadPoolExecutor
import json
from pathlib import Path
from tempfile import TemporaryDirectory
import sys
import build
import server_smoke

MODULE="https://meta.fabricmc.net/v2/versions/loader/1.21.1/0.20.0/server/json"
# The profile includes volatile timestamps. Pin the library set itself.
LIBRARIES={
    "org.ow2.asm:asm:9.11":"5fe3b469b8646e5bc53a897840952d63b712d4923d2a7a26aebc585f1fec7676",
    "org.ow2.asm:asm-analysis:9.11":"a1421c20978ca0a330f241b17923a751a23fb1c9423fda1aba7591bb086b01d8",
    "org.ow2.asm:asm-commons:9.11":"fcff37e6a0227a9f5ee81a7c07f51249307fa15889b56a359ae6f773c164c22b",
    "org.ow2.asm:asm-tree:9.11":"da8ad24d0bf7efb0674a906f59a7d441692b641718371f3bce6762b191a169fd",
    "org.ow2.asm:asm-util:9.11":"d5a23a677f31b8a7d2419895906e1fcbd9ac995beffb20944c8610c1bc377609",
    "net.fabricmc:sponge-mixin:0.17.5+mixin.0.8.7":"03f0065023bfc3045d71bfb99872451d9ad5a0800a5a0dac34ab8c7d5c134f5d",
    "net.fabricmc:intermediary:1.21.1":"6059157dfb4a536ec151697004f74f6004b7d346b289c2f89849e0e585aa36fa",
    "net.fabricmc:fabric-loader:0.20.0":"911ad609f6faf309401fae4f5c8a20e665c11b475d66befc41dd35ea6f41e15e",
}

def configure():
    server_smoke.LIBRARIES=LIBRARIES
    build.API="0.116.19+1.21.1"
    build.FABRIC_HASHES["fabric-api-"+build.API+".jar"]="45eaea339da225d036151f1781566fd57359679f565e4677e040e448617db86d"

def fetch(entry):
    key,digest=entry
    group,name,version=key.split(":")
    rel=f"{group.replace('.', '/')}/{name}/{version}/{name}-{version}.jar"
    return build.artifact("https://maven.fabricmc.net/"+rel,digest)

if __name__=="__main__":
    configure()
    with ThreadPoolExecutor(max_workers=3) as pool:
        for p in pool.map(fetch,LIBRARIES.items()):
            print(p.name,flush=True)
    if len(sys.argv)>1:
        import game_circuit
        scenario=sys.argv.pop(1)
        if scenario not in ("district","circuit","ticket") or "--deps-root" in sys.argv:
            sys.exit("Expected: loader020.py [district|circuit|ticket JAR [options]]; no custom classpath")
        game_circuit.main(scenario)
        sys.exit(0)
    version=json.loads((build.ROOT/"src/main/resources/fabric.mod.json").read_bytes())["version"]
    jar=build.ROOT/"build/verified"/f"harmony380-{version}.jar"
    with TemporaryDirectory(prefix="harmony380-matrix-") as tmp:
        server_smoke.run(Path(tmp),jar,version)
