"""Decode the supported N64 dumps locally. Never execute ROM code."""
import hashlib
import io
import struct
from functools import lru_cache

from PIL import Image

SHA1 = {"us": "ed7bef5a306f88c0a6e96b15e71fee2ef32058f3",
        "de": "6a25903e733f071e7d6ea54529b7fd60b760cda3"}


def load_rom(path, region):
    if path.stat().st_size != 0x2000000:
        raise ValueError(f"{path.name}: expected an uncompressed 32 MiB ROM")
    data = path.read_bytes()
    stride = {b'\x37\x80': 2, b'\x40\x12': 4}.get(data[:2])
    if stride:
        result = bytearray(len(data))
        for i in range(stride):
            result[i::stride] = data[stride-1-i::stride]
        data = bytes(result)
    if hashlib.sha1(data).hexdigest() != SHA1[region]:
        expected = "USA v1.0" if region == "us" else "Germany"
        raise ValueError(f"{path.name}: expected Pokemon Stadium ({expected})")
    return data


def yay0(rom, base):
    magic, size, links, literals = struct.unpack_from(">4sIII", rom, base)
    if magic != b'Yay0' or size > 0x1000000:
        raise ValueError(f"Invalid compressed archive at {base:x}")
    links += base
    literals += base
    flags = base + 16
    buf = bytearray()
    while len(buf) < size:
        mask = rom[flags]
        flags += 1
        for bit in (128, 64, 32, 16, 8, 4, 2, 1):
            if mask & bit:
                buf.append(rom[literals])
                literals += 1
            else:
                token = struct.unpack_from(">H", rom, links)[0]
                links += 2
                distance = (token & 4095) + 1
                length = (token >> 12) + 2
                if length == 2:
                    length = rom[literals] + 18
                    literals += 1
                for _ in range(length):
                    buf.append(buf[-distance])
            if len(buf) >= size:
                break
    return bytes(buf)


def rgba16(raw):
    colors = [(x << 3) | (x >> 2) for x in range(32)]
    return b''.join(bytes((colors[p >> 11], colors[p >> 6 & 31],
                           colors[p >> 1 & 31], 255 * (p & 1)))
                    for p, in struct.iter_unpack('>H', raw))


def decoder(rom, region):
    @lru_cache(maxsize=10)
    def archive(start):
        if rom.startswith(b'PERS-SZP', start):
            return yay0(rom, start + 24)
        return memoryview(rom)[start:]

    def decode(spec):
        start, off = spec[region]
        fmt = spec['fmt']
        w, h = spec['size']
        if fmt == 'JPEG':
            end = rom.index(b'\xff\xd9', start) + 2
            with Image.open(io.BytesIO(rom[start:end])) as img:
                if img.size != (w, h):
                    raise ValueError(f"Unexpected JPEG dimensions at {start:x}")
                return img.convert("RGB")
        buf = archive(start)
        count = w * h
        bits = int(fmt.lstrip("RGBAIC"))
        raw = bytes(buf[off:off+(count*bits+7)//8])
        if bits == 4:
            raw = bytes(v for p in raw for v in (p >> 4, p & 15))[:count]
        if fmt.startswith("CI"):
            pal = spec["palette"]
            raw = b''.join(buf[pal+2*i:pal+2*i+2] for i in raw)
            fmt = "RGBA16"
        if fmt == "RGBA16":
            raw = rgba16(raw)
        elif fmt in ("I4", "I8"):
            raw = b''.join(bytes([p * (17 if bits == 4 else 1)]) * 4 for p in raw)
        elif fmt == "IA16":
            raw = b''.join(bytes([p]*3+[a]) for p, a in zip(raw[::2], raw[1::2]))
        elif fmt == "IA8":
            raw = b''.join(bytes([p//16*17]*3+[p%16*17]) for p in raw)
        elif fmt == "IA4":
            raw = b''.join(bytes([round((p >> 1)*255/7)]*3+[255*(p & 1)]) for p in raw)
        elif fmt != "RGBA32":
            raise ValueError(fmt)
        return Image.frombytes("RGBA", (w, h), raw)
    return decode
