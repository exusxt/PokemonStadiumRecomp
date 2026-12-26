"""Decode the supported N64 dumps locally. Never execute ROM code."""
import hashlib
import io
import struct
from functools import lru_cache

from PIL import Image

SHA1 = {"us": "ed7bef5a306f88c0a6e96b15e71fee2ef32058f3",
        "it": "db5f2797c377fa8957b97465fc5738d6999ff240",
        "fr": "4f7267ccaba4a8a9b0ae2cb89e191bc69b153ddc",
        "es": "f39911ad0bedccc3e44d4338507c73bfa97856bf",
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
        expected = {"us": "USA v1.0", "de": "Germany", "fr": "France", "es": "Spain", "it": "Italy"}[region]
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


# US display-list addresses -> (France, Spain, Italy). Shared graphics use the
# required US image. See src/main/language.cpp for the runtime layout.
LOCAL_ART = {
    0x4A21C0: (0x493C60, 0x4973E0, 0x493C90), 0x4BD6B0: (0x4B2230, 0x4B62E0, 0x4B2320),
    0x4BE810: (0x4B3390, 0x4B7440, 0x4B3480), 0x4D1330: (0x4C5E60, 0x4C9350, 0x4C5EF0),
    0x4EB0C0: (0x4DFEB0, 0x4E3A80, 0x4E10A0), 0x5046B0: (0x4F7DB0, 0x4FB780, 0x4F9200),
    0x52ABA0: (0x51E2A0, 0x521C70, 0x51F6E0), 0x5F92A0: (0x5ECA20, 0x5F0440, 0x5EDDA0),
    0x5FFC30: (0x5F3C60, 0x5F6A90, 0x5F4AE0), 0x613110: (0x607600, 0x60B4E0, 0x6090B0),
    0x6230D0: (0x617E20, 0x61B1F0, 0x619240), 0x66E1D0: (0x663190, 0x666FF0, 0x664A80),
    0x675FA0: (0x66B090, 0x66EC50, 0x66C660), 0x6B0FB0: (0x68BE50, 0x690AA0, 0x68CC90),
    0x6C1AB0: (0x69D0F0, 0x6A1FA0, 0x69E180), 0x6E2FC0: (0x6BE600, 0x6C34B0, 0x6BF690),
    0x6ECE80: (0x6C8360, 0x6CD360, 0x6C93A0), 0x701E50: (0x6DCCB0, 0x6E1740, 0x6DD9C0),
    0x584DD0: (0x578540, 0x57BF10, 0x5798B0), 0x12454F0: (0x121F500, 0x121F500, 0x121F500),
    0x14F7BA0: (0x14D1BB0, 0x14D1BB0, None), 0x14FC820: (0x14D6BE0, None, None),
}


def local_archive(us, local, start, region):
    if start == 0x880B10:
        return local[0x85EB10:0x85EB10+3200]
    offset = LOCAL_ART.get(start, (None, None, None))[('fr', 'es', 'it').index(region)]
    if offset is None:
        return us
    data = yay0(local, offset + 24)
    # Normalize UI tile order. For models only replace the texture slices.
    if start == 0x4BE810 and region != 'es':
        return data[:0x6C00] + data[0x7620:0x14F00] + data[0x6C00:0x7620] + data[0x14F00:]
    if start == 0x5046B0 and region == 'it':
        return data[:0x28EC0] + data[0x294E0:0x2EE60] + data[0x28EC0:0x294E0]
    if start == 0x4EB0C0:
        if region == 'it':
            return (data[0x7C40:0x16460] + data[:0xA20] + data[0x16460:0x1EFC0] +
                    data[0x1040:0x7C40] + data[0x1EFC0:0x230C0] + data[0xA20:0x1040] + data[0x230C0:])
        if region == 'fr':
            return data[:0xF240] + data[0x15E40:0x1E9A0] + data[0xF240:0x15E40] + data[0x1E9A0:]
        return data[0xA20:0xF240] + data[:0xA20] + data[0xF240:]
    slices = {
        0x584DD0: [(0x5180, 0x5180, 0x800)],
        0x12454F0: [(0x1040, 0x1040, 0x400)],
        0x14F7BA0: [(0x2140, 0x840, 0x800), (0x3940, 0x1840, 0x800)],
        0x14FC820: [(0x1D78, 0x840, 0x800), (0x2D78, 0x1840, 0x800)],
    }
    if start in slices:
        result = bytearray(us)
        for dst, src, size in slices[start]:
            result[dst:dst+size] = data[src:src+size]
        return bytes(result)
    return data


def decoder(rom, region, local=None):
    @lru_cache(maxsize=10)
    def archive(start):
        if rom.startswith(b'PERS-SZP', start):
            data = yay0(rom, start + 24)
        else:
            data = memoryview(rom)[start:]
        return local_archive(data, local, start, region) if local is not None else data

    def decode(spec):
        start, off = spec['us' if local is not None else region]
        fmt = spec['fmt']
        w, h = spec['size']
        if fmt == 'JPEG':
            source = rom
            if local is not None and start == 0x3E3600:
                source = local
                start = {'fr': 0x3D62E0, 'es': 0x3D6350, 'it': 0x3D62B0}[region]
            end = source.index(b'\xff\xd9', start) + 2
            with Image.open(io.BytesIO(source[start:end])) as img:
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
