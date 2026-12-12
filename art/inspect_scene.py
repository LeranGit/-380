"""Build a self-contained HTML model inspector using the release GLB and local stills."""
import base64
import gzip
import json
import re
import struct
import sys
from pathlib import Path


def encode(data):
    return base64.b64encode(data).decode('ascii')


def build(source, output, *, preview=False):
    root = Path(__file__).resolve().parents[1]
    model = source.read_bytes()
    magic, version, length, n = struct.unpack('<4sIII', model[:16])
    assert magic == b'glTF' and version == 2 and length == len(model)
    scene = json.loads(model[20:20+n])
    assert scene['nodes'][4]['name'] == '屋顶与天花'
    assert len(scene['nodes']) == 16
    docs = root / 'docs'
    links = {}
    for name in ['tongcheng.md', 'tongcheng-05.md', 'track.md', 'references.md']:
        s = (docs / name).read_text('utf-8')
        links.update(re.findall(r'\[([^\]]+)\]\((https?://[^)]+)\)', s))
    links['客室座席'] = re.search(r'三联座、靠背和扶手.*?\[照片\]\((.*?)\)', s)[1]
    links['桐城东站站名牌'] = 'https://bkimg.cdn.bcebos.com/pic/d4628535e5dde71190ef2e3cbfb6d91b9d16fcfacbfa'
    page = (root / 'art/scene.html').read_text('utf-8')
    selected = {k: v for k, v in links.items() if repr(k) in page}
    for values in re.findall(r",(\['[^\[\]]+?'\])\]", page):
        assert all(k in selected for k in re.findall(r"'([^']+)'", values))
    cameras = page.split('const views=[', 1)[1].split('\n]', 1)[0]
    names = [line.split("'")[3] for line in cameras.splitlines() if line.startswith("['")]
    assert len(names) == len(set(names)) > 0, 'Duplicate or missing camera IDs'
    posters = {} if preview else {name: encode((docs / 'east061' / (name+'.jpg')).read_bytes())
                                   for name in names}
    payload = dict(refs=selected, model=encode(gzip.compress(model, 6, mtime=0)), posters=posters)
    output.write_text(page.replace('/*SCENE_DATA*/null', json.dumps(payload, ensure_ascii=False)), 'utf-8')
    print(output, output.stat().st_size, 'bytes')


if __name__ == '__main__':
    build(*map(Path, sys.argv[1:]))
