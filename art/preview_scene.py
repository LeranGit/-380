"""Render fallback JPEGs from the viewer itself. Requires Playwright and Chromium.

python3 art/preview_scene.py build/scene.glb build/viewer.html
Optional --only front steps ... for refreshing individual posters.
"""
import argparse
import os
import tempfile
from pathlib import Path

from playwright.sync_api import sync_playwright

from inspect_scene import build


def capture(source, outdir, only, width):
    outdir.mkdir(exist_ok=True, parents=True)
    with tempfile.TemporaryDirectory() as d, sync_playwright() as api:
        path = Path(d) / 'preview.html'
        build(source, path, preview=True)
        browser = api.chromium.launch(
            executable_path=os.environ.get('H380_CHROMIUM'),
            args=['--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--enable-webgl',
                  '--disable-dev-shm-usage'], headless=True)
        page = browser.new_page(viewport={'width': width, 'height': round(width*9/16)},
                                offline=True, device_scale_factor=1)
        errors = []
        page.on('pageerror', lambda exc: errors.append(str(exc)))
        page.on('console', lambda m: errors.append(m.text) if m.type == 'error' else None)
        page.goto(path.as_uri())
        page.wait_for_function('mode !== 0', timeout=90000)
        assert page.evaluate('mode === 1'), errors
        page.add_style_tag(content='header, footer, #tip, #tour, .knobs, #readout{display:none!important}')
        names = page.evaluate('views.map(v=>v[3])')
        if only:
            assert not set(only)-set(names), set(only)-set(names)
        for i, name in enumerate(names):
            if only and name not in only:
                continue
            page.evaluate('''async i=>{
                choose(i);
                const wait=()=>new Promise(requestAnimationFrame);
                await document.fonts.ready;await wait();await wait();
                if(mode!==1)throw Error("WebGL context lost");
            }''', i)
            file = outdir / (name+'.jpg')
            page.screenshot(path=file, type='jpeg', quality=90)
            print(i+1, name, file.stat().st_size, flush=True)
            assert not errors, errors
        browser.close()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('model', type=Path)
    parser.add_argument('html', nargs='?', type=Path)
    parser.add_argument('--only', nargs='+')
    default = Path(__file__).resolve().parents[1] / 'docs' / 'east061'
    parser.add_argument('--directory', type=Path, default=default)
    parser.add_argument('--width', type=int, default=1280)
    args = parser.parse_args()
    if args.html and args.directory != default:
        parser.error('A full viewer uses posters in docs/east061. Omit --directory.')
    capture(args.model, args.directory, args.only, args.width)
    if args.html:
        build(args.model, args.html)


if __name__ == '__main__':
    main()
