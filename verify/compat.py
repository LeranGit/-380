"""Also compile on the earlier 1.21 (no patch number) production ABI."""
import build,server_smoke
from pathlib import Path
from tempfile import TemporaryDirectory
from zipfile import ZipFile
import sys

def configure():
    build.MC='1.21'
    build.VERSION_HASH='54a701286f1497d9781f97095f3b5ad0bf027c4d'
    build.VERSION_URL=f'https://piston-meta.mojang.com/v1/packages/{build.VERSION_HASH}/{build.MC}.json'
    build.GAME_HASH='0e9a07b9bb3390602f977073aa12884a4ce12431'
    build.CACHE=build.CACHE.parent/build.MC
    build.FABRIC_HASHES.update({
        'fabric-api-0.102.0+1.21.jar':'7ec0e5a11e77957fe1ed0328487921a8211bb7eace14298cd74635bec61a3f26',
        'intermediary-1.21-v2.jar':'5567849f76f552ec3dac68bbb1da92d345e588bc28416cc176bfb9dda1bfd1ec'})
    build.API='0.102.0+1.21'
    del server_smoke.LIBRARIES['net.fabricmc:intermediary:1.21.1']
    server_smoke.LIBRARIES['net.fabricmc:intermediary:1.21']='922a24a6ba124abb8e8140647ee855fc643373a930b5e3363aacc0262e748da0'

if __name__=='__main__':
    configure()
    with TemporaryDirectory() as d:
        root=Path(d)
        classes=build.compile_mod(build.ROOT,root,build.classpath(root))
        version=build.json.loads((build.ROOT/'src/main/resources/fabric.mod.json').read_bytes())['version']
        jar=build.ROOT/'build/verified'/f'harmony380-{version}.jar'
        with ZipFile(jar) as data:
            changed=[f.name for f in classes.rglob('*.class') if data.read(f.relative_to(classes).as_posix())!=f.read_bytes()]
        print('Different bytecode on 1.21:',changed)
        if changed: raise ValueError("Check ABI differences")
    if '--smoke' in sys.argv:
        with TemporaryDirectory() as d:
            server_smoke.run(Path(d),jar,build.json.loads((build.ROOT/'src/main/resources/fabric.mod.json').read_bytes())['version'])
