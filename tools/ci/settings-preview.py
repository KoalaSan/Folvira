"""Downsample synthetic Android PNG screenshots using only the Python standard library.
Full PNGs remain in the CI artifact. Preview chunks are limited to avoid oversized log lines.
"""
from pathlib import Path
import base64
import struct
import zlib

def chunk(tag, raw):
    return struct.pack(">I", len(raw)) + tag + raw + struct.pack(">I", zlib.crc32(tag + raw) & 0xFFFFFFFF)

def paeth(a, b, c):
    p = a + b - c
    pa, pb, pc = abs(p-a), abs(p-b), abs(p-c)
    return a if pa <= pb and pa <= pc else (b if pb <= pc else c)

def thumbnail(path):
    raw = path.read_bytes()
    assert raw[:8] == b"\x89PNG\r\n\x1a\n"
    pos, data = 8, []
    while pos < len(raw):
        size = struct.unpack_from(">I", raw, pos)[0]
        tag = raw[pos+4:pos+8]
        payload = raw[pos+8:pos+8+size]
        pos += size+12
        if tag == b"IHDR":
            w,h,depth,color,compression,filter_method,interlace = struct.unpack(">IIBBBBB",payload)
        elif tag == b"IDAT":
            data.append(payload)
        elif tag == b"IEND":
            break
    assert depth == 8 and color in (2,6) and interlace == 0 and filter_method == 0
    bpp = 3 if color == 2 else 4
    unpacked = zlib.decompress(b"".join(data))
    row_len = w*bpp
    assert len(unpacked) == h*(row_len+1)
    scale = min(1.0, 420/w, 950/h)
    nw, nh = max(1,int(w*scale)), max(1,int(h*scale))
    ys = {min(h-1,int(y*h/nh)): y for y in range(nh)}
    xs = [min(w-1,int(x*w/nw))*bpp for x in range(nw)]
    previous = bytearray(row_len)
    output = []
    for y in range(h):
        start = y*(row_len+1)
        mode = unpacked[start]
        row = bytearray(unpacked[start+1:start+1+row_len])
        if mode == 1:
            for i in range(bpp,row_len): row[i] = (row[i]+row[i-bpp])&255
        elif mode == 2:
            for i in range(row_len): row[i] = (row[i]+previous[i])&255
        elif mode == 3:
            for i in range(row_len):
                a = row[i-bpp] if i >= bpp else 0
                row[i] = (row[i]+((a+previous[i])//2))&255
        elif mode == 4:
            for i in range(row_len):
                a = row[i-bpp] if i >= bpp else 0
                c = previous[i-bpp] if i >= bpp else 0
                row[i] = (row[i]+paeth(a,previous[i],c))&255
        else:
            assert mode == 0
        if y in ys:
            output.append(b"\x00" + b"".join(row[i:i+3] for i in xs))
        previous = row
    assert len(output) == nh
    return (b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR",struct.pack(">IIBBBBB",nw,nh,8,2,0,0,0))
            + chunk(b"IDAT",zlib.compress(b"".join(output),6)) + chunk(b"IEND",b""))

paths = sorted(Path("reports/settings-ui/suite-settings").glob("[0-9][0-9]-*.png"))
final = Path("reports/settings-ui/final.png")
if final.exists(): paths.append(final)
for path in paths:
    try:
        encoded = base64.b64encode(thumbnail(path)).decode("ascii")
        parts = [encoded[i:i+8000] for i in range(0,len(encoded),8000)]
        for idx, part in enumerate(parts):
            print(f"FOLVIRA_PREVIEW {path.stem} {idx+1}/{len(parts)} {part}")
    except Exception as error:
        print(f"Preview unavailable for {path.name}: {type(error).__name__}; full PNG remains in artifact")
