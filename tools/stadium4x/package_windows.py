"""Build the portable Windows archive from verified local dependencies."""
import argparse
import hashlib
from pathlib import Path
import zipfile

from builder import HERE, MODELS, GROUPS

# python.org embeddable 3.13.17 amd64, PyPI Pillow 13.0.0 cp313 win_amd64
RUNTIME = {
    'python.zip': '9e35319bffedab8b36ad44d8f377cb4f1733bcec257a0b6d04d94f01486ddb38',
    'pillow.zip': '9dda0788a9932776a75d8bcc020076edc308ce2508b51f6739a45e3158b3fc42',
}


def checked(path, expected):
    with path.open('rb') as f:
        if hashlib.file_digest(f, 'sha256').hexdigest() != expected:
            raise ValueError(f'Bad checksum: {path}')
    return path


def package(runtime, models, target):
    base = 'Stadium4x-Builder/'
    with zipfile.ZipFile(target, 'x', zipfile.ZIP_DEFLATED) as out:
        for name in ['builder.py', 'rom.py', 'Stadium4x.cmd', 'layout.json', 'README.md']:
            out.write(HERE / name, base + name)
        out.write(HERE.parent.parent / 'COPYING', base + 'COPYING')
        for group in GROUPS:
            out.write(HERE / 'workflows' / (group+'.chn'), base+'workflows/'+group+'.chn')
        for name, digest in RUNTIME.items():
            with zipfile.ZipFile(checked(runtime / name, digest)) as inner:
                for k in inner.namelist():
                    data = inner.read(k)
                    if k == 'python313._pth':
                        data = b'python313.zip\r\n.\r\n..\r\n'
                    out.writestr(base+'runtime/'+k, data)
        for name, digest in MODELS.items():
            out.write(checked(models / name, digest), base+'Models/'+name, zipfile.ZIP_STORED)
    with zipfile.ZipFile(target) as z:
        if z.testzip() or any(n.lower().endswith(('.png','.z64','.n64','.v64','.htc')) for n in z.namelist()):
            raise ValueError('Unexpected or invalid file in archive')


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    for arg in ('runtime', 'models', 'target'):
        parser.add_argument(arg, type=Path)
    args = parser.parse_args()
    package(args.runtime, args.models, args.target)
