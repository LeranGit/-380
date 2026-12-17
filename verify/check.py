"""Run actual production-jar classes on a plain JVM. Build the jar first."""
from pathlib import Path
import json
import os
import subprocess
import sys
from tempfile import TemporaryDirectory

ROOT=Path(__file__).resolve().parents[1]

def run(command):
    subprocess.run(command,cwd=ROOT,check=True)

def main():
    version=json.loads((ROOT/'src/main/resources/fabric.mod.json').read_bytes())['version']
    jar=ROOT/f'build/verified/harmony380-{version}.jar'
    if not jar.is_file():
        sys.exit('Run python3 verify/build.py first')
    run([sys.executable,'-B','art/check.py'])
    run([sys.executable,"-B","art/track_check.py"])
    run([sys.executable,'-B','wire/verify.py'])
    with TemporaryDirectory() as d:
        sources=[]
        for folder in ['tests','geometry/integration','geometry/src/test','sim/src/test','client/src/test']:
            sources.extend(sorted((ROOT/folder).rglob('*.java')))
        run(['java','-m','jdk.compiler/com.sun.tools.javac.Main','-encoding','UTF-8','-cp',jar,'-d',d,*sources])
        cp=os.pathsep.join([str(jar),d])
        for test in ['rail380.client.PlanarCutsTest','rail380.test.SeatStepsTest','rail380.test.GatePathTest','rail380.test.ExitLeafTest','rail380.test.CircuitTest','rail380.test.LocalStationTest','rail380.test.StationPracticalTest','rail380.test.StationPrintTest','rail380.test.MonumentDetailsTest','rail380.client.StationLightTest','rail380.test.LoopWorksTest','rail380.test.EarthworksTest','rail380.test.RailClearanceTest','rail380.test.LeadChunksTest','rail380.test.ShuttleTest','rail380.test.GangwayTest','rail380.client.TrayTest','rail380.test.PassengerInfoTest','rail380.client.WalkAtSpeedTest','rail380.test.Trial','rail380.test.StationTest','rail380.test.LiftTest','rail380.test.PassengerTest','rail380.geometry.RouteTest','GeoPilot','rail380.client.RailSceneTest','rail380.client.RingSceneTest','rail380.sim.PilotTest']:
            extra=['10000','20000'] if '--full' in sys.argv and test.endswith('.PilotTest') else []
            run(['java','-Xmx768m','-cp',cp,test,*extra])
if __name__=='__main__':
    main()
