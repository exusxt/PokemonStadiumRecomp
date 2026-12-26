"""Package the Linux launcher, model weights and optional CPython 3.13 Pillow wheel contents."""
import argparse
import tarfile
from pathlib import Path

from builder import GROUPS, HERE, MODELS
from package_windows import checked


def package(models, target, pillow):
    base = 'Stadium4x-Builder/'
    for name, digest in MODELS.items():
        checked(models / name, digest)
    with tarfile.open(target, 'x:gz', compresslevel=1) as archive:
        for name in ('Stadium4x.sh', 'builder.py', 'rom.py', 'layout.json', 'README.md'):
            archive.add(HERE / name, base + name)
        archive.add(HERE.parent.parent / 'COPYING', base + 'COPYING')
        for group in GROUPS:
            name = f'workflows/{group}.chn'
            archive.add(HERE / name, base + name)
        for name in MODELS:
            archive.add(models / name, base + 'Models/' + name)
        if pillow:
            for name in ('PIL', 'pillow.libs', 'pillow-13.0.0.dist-info'):
                for path in sorted((pillow / name).rglob('*')):
                    if path.is_file() and '__pycache__' not in path.parts:
                        archive.add(path, base + 'vendor/' + path.relative_to(pillow).as_posix())


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('models', type=Path)
    parser.add_argument('target', type=Path)
    parser.add_argument('--pillow', type=Path, help='Extracted CPython 3.13 manylinux x86_64 Pillow 13 wheel')
    args = parser.parse_args()
    package(args.models, args.target, args.pillow)
