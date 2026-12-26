"""Portable two-stage Stadium4x builder. No network access at runtime."""
import argparse
import gzip
import hashlib
import json
import os
from pathlib import Path
import shutil
import struct
import tempfile
import traceback
from functools import lru_cache

from PIL import Image
from rom import decoder, load_rom

HERE = Path(__file__).resolve().parent
TEMPLATE_ROOT = r'C:\Stadium4x'
DEFAULT = Path(TEMPLATE_ROOT) if os.name == 'nt' else Path.home() / 'Stadium4x'
LAYOUT = (HERE / 'layout.json').read_bytes()
VERSION = hashlib.sha256(LAYOUT).hexdigest()
FILES, TILES = (json.loads(LAYOUT)[k] for k in ('files', 'tiles'))
GROUPS = ('01-Modelle', '02-Menues', '03-Illustrationen', '04-Symbole')
MODELS = {
    'TextureDAT2.safetensors': '5851f91a4c95d803c919dd279a9353e32b212495cf54c5fbc868eed23b9f068b',
    'Siax.pth': '560424d9f68625713fc47e9e7289a98aabe1d744e1cd6a9ae5a35e9957fd127e',
}
HEADER = struct.Struct('<QIIIHHBI')


def relative(name):
    return Path(GROUPS[FILES[name]['group']]) / name


def project_files(folder, dest):
    for group in GROUPS:
        for part in ('Input', 'Output'):
            (folder / part / group).mkdir(parents=True)
        template = HERE / 'workflows' / (group + '.chn')
        wf = json.loads(template.read_bytes())
        for node in wf['content']['nodes']:
            values = node['data']['inputData']
            for key, value in values.items():
                if isinstance(value, str) and value.startswith(TEMPLATE_ROOT + '\\'):
                    values[key] = str(dest.joinpath(*value[len(TEMPLATE_ROOT)+1:].split('\\')))
        data = json.dumps(wf['content'], ensure_ascii=False, separators=(',', ':'))
        wf['checksum'] = hashlib.md5(data.encode()).hexdigest()
        (folder / template.name).write_text(json.dumps(wf, ensure_ascii=False), encoding='utf8')
    (folder / 'Models').mkdir()
    for model, expected in MODELS.items():
        path = HERE / 'Models' / model
        if not path.is_file():
            raise FileNotFoundError(f'Missing model {path}. See README.md.')
        with path.open('rb') as f:
            if hashlib.file_digest(f, 'sha256').hexdigest() != expected:
                raise ValueError(f'Unexpected model checksum: {path}')
        shutil.copyfile(path, folder / 'Models' / model)
    shutil.copyfile(HERE / 'README.md', folder / 'README.md')


def export(us, german, dest, *, fr=None, es=None, it=None):
    if dest.exists() and (not dest.is_dir() or any(dest.iterdir())):
        raise FileExistsError(f'{dest} is not empty. Move your existing project first.')
    rom = load_rom(us, 'us')
    region = 'us'
    if german:
        rom = load_rom(german, 'de')
        region = 'de'
    local = None
    for code, path in [('fr', fr), ('es', es), ('it', it)]:
        if path:
            region = code
            local = load_rom(path, code)
    decode = decoder(rom, region, local)
    dest.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(dir=dest.parent, prefix='stadium4x-') as tmp:
        folder = Path(tmp) / 'Stadium4x'
        project_files(folder, dest)
        alpha = []
        for i, (name, spec) in enumerate(FILES.items(), 1):
            img = decode(spec)
            if img.mode == 'RGBA' and img.getchannel('A').getextrema()[0] < 255:
                alpha.append(name)
            img.save(folder / 'Input' / relative(name), compress_level=3)
            if i % 250 == 0:
                print(f'PNG  {i}/{len(FILES)}', flush=True)
        state = dict(layout=VERSION, region=region, alpha=alpha)
        (folder / 'project.json').write_text(json.dumps(state), encoding='utf8')
        if dest.exists():
            dest.rmdir()  # only succeeds for an empty directory
        folder.rename(dest)
    print(f'{len(FILES)} PNGs ({region.upper()}) -> {dest}')


def validate(dest, transparent):
    errors = []
    for name, spec in FILES.items():
        path = dest / 'Output' / relative(name)
        try:
            with Image.open(path, formats=['PNG']) as img:
                size = tuple(v * 4 for v in spec['size'])
                if img.size != size:
                    raise ValueError(f'expected {size}, got {img.size}')
                img.load()
                if name in transparent and img.convert('RGBA').getchannel('A').getextrema()[0] == 255:
                    raise ValueError('missing transparency')
        except (ValueError, OSError, SyntaxError) as exc:
            errors.append(f'{relative(name)} - {exc}')
    if errors:
        log = dest / 'check-errors.txt'
        log.write_text('\n'.join(errors), encoding='utf8')
        raise ValueError(f'{len(errors)} missing/invalid PNGs. See {log}\n' + '\n'.join(errors[:3]))


def verify(stream):
    if stream.read(4) != bytes.fromhex('00000240'):
        raise ValueError('Invalid HTC header')
    for key, (_, _, _, w, h) in TILES.items():
        record = HEADER.unpack(stream.read(HEADER.size))
        length = w*h*64
        if (record != (int(key,16), 4*w, 4*h, 0x8058, 0x1908, 0x1401, 1, length)
                or len(stream.read(length)) != length):
            raise ValueError(f'Invalid HTC entry {key}')
    if stream.read(1):
        raise ValueError('Unexpected HTC data')


def build(dest):
    state = json.loads((dest / 'project.json').read_bytes())
    region = state['region']
    if state['layout'] != VERSION or region not in ('de', 'us', 'fr', 'es', 'it'):
        raise ValueError('Incompatible project. Use the builder that exported it.')
    print('Checking PNGs ...', flush=True)
    validate(dest, set(state['alpha']))

    @lru_cache(maxsize=4)
    def image(name):
        with Image.open(dest / 'Output' / relative(name), formats=['PNG']) as im:
            return im.convert('RGBA')

    target = dest / f'Stadium-{region.upper()}-4x.htc'
    with tempfile.TemporaryDirectory(dir=dest) as tmp:
        path = Path(tmp) / 'pack.htc'
        with gzip.open(path, 'wb', compresslevel=2) as stream:
            stream.write(bytes.fromhex('00000240'))
            for i, (key, (name, x, y, w, h)) in enumerate(TILES.items(), 1):
                tile = image(name).crop((4*x, 4*y, 4*(x+w), 4*(y+h)))
                pixels = tile.tobytes()
                stream.write(HEADER.pack(int(key,16), 4*w, 4*h, 0x8058, 0x1908, 0x1401, 1, len(pixels)))
                stream.write(pixels)
                if i % 2000 == 0:
                    print(f'HTC  {i}/{len(TILES)}', flush=True)
        print('Checking HTC ...', flush=True)
        with gzip.open(path, 'rb') as stream:
            verify(stream)
        path.replace(target)
    print(f'{len(TILES)} textures -> {target}')


def pick(title):
    if os.name != 'nt':
        import subprocess
        if shutil.which('zenity') and (os.getenv('DISPLAY') or os.getenv('WAYLAND_DISPLAY')):
            result = subprocess.run(['zenity', '--file-selection', '--title', title],
                                    stdout=subprocess.PIPE, text=True)
            if result.returncode == 0 and result.stdout.strip():
                return Path(result.stdout.rstrip('\n'))
            if result.returncode == 1:
                raise SystemExit(0)
        name = input(f'{title} — ROM path: ').strip().strip('"').strip("'")
        if not name:
            raise SystemExit(0)
        return Path(name).expanduser()
    import ctypes as c
    from ctypes import wintypes as w

    class OpenFile(c.Structure):
        _fields_ = [('size', w.DWORD), ('owner', w.HWND), ('instance', w.HINSTANCE),
                    ('filters', w.LPCWSTR), ('custom', w.LPWSTR), ('maxCustom', w.DWORD),
                    ('index', w.DWORD), ('file', w.LPWSTR), ('maxFile', w.DWORD),
                    ('fileTitle', w.LPWSTR), ('maxTitle', w.DWORD), ('dir', w.LPCWSTR),
                    ('title', w.LPCWSTR), ('flags', w.DWORD), ('offset', w.WORD),
                    ('extension', w.WORD), ('defaultExt', w.LPCWSTR), ('data', c.c_void_p),
                    ('hook', c.c_void_p), ('template', w.LPCWSTR), ('reserved', c.c_void_p),
                    ('reserved2', w.DWORD), ('flagsEx', w.DWORD)]

    buf = c.create_unicode_buffer(32768)
    dlg = OpenFile(size=c.sizeof(OpenFile), file=c.cast(buf, w.LPWSTR), maxFile=len(buf),
                   title=title, filters='N64 ROM\0*.z64;*.v64;*.n64\0All files\0*.*\0\0',
                   flags=0x80000 | 0x1000 | 0x800 | 8)
    if not c.windll.comdlg32.GetOpenFileNameW(c.byref(dlg)):
        err = c.windll.comdlg32.CommDlgExtendedError()
        if err:
            raise OSError(f'Windows file picker error {err}')
        raise SystemExit(0)
    return Path(buf.value)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('action', nargs='?', choices=['export', 'build'])
    parser.add_argument('--us', type=Path)
    language = parser.add_mutually_exclusive_group()
    for code in ('de', 'fr', 'es', 'it'):
        language.add_argument('--' + code, type=Path)
    parser.add_argument('--folder', type=Path, default=DEFAULT)
    args = parser.parse_args()
    args.folder = args.folder.expanduser().resolve()
    print(f'Project: {args.folder}')
    if not args.action:
        print('Stadium4x  |  Pokemon Stadium\n')
        print('1  ROMs entpacken / Extract ROMs (USA + Deutsch)')
        print('2  ROM entpacken / Extract ROM (USA only)')
        print('3  Upscaling fertig / Build HTC')
        print('4  Extraire les textures / Extract ROMs (USA + France)')
        print('5  Extraer texturas / Extract ROMs (USA + Spain)')
        print('6  Estrai texture / Extract ROMs (USA + Italy)')
        print('0  Ende / Exit')
        choice = input('> ').strip()
        if choice in ('1', '2', '4', '5', '6'):
            args.action = 'export'
            args.us = pick('Pokemon Stadium - USA v1.0')
            if choice == '1':
                args.de = pick('Pokemon Stadium - Germany / Deutsch')
            elif choice == '4':
                args.fr = pick('Pokemon Stadium - France')
            elif choice == '5':
                args.es = pick('Pokemon Stadium - Spain')
            elif choice == '6':
                args.it = pick('Pokemon Stadium - Italy')
        elif choice == '3':
            args.action = 'build'
        else:
            return
    if args.action == 'export':
        if not args.us:
            parser.error('export requires --us')
        export(args.us, args.de, args.folder, fr=args.fr, es=args.es, it=args.it)
        print('chaiNNer: 01-04 nacheinander starten / run workflows 01-04, then choose 3.')
    else:
        build(args.folder)
    if os.name == 'nt' and args.folder == DEFAULT:
        os.startfile(str(args.folder))


if __name__ == '__main__':
    try:
        main()
    except Exception as exc:
        print(f'Fehler / Error: {exc}')
        traceback.print_exc()
        raise SystemExit(1)
