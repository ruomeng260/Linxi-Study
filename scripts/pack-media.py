"""Create an offline, certificate-bound media pack for a local APK build.
The signing certificate is public. This discourages casual copying, not reverse engineering.
Usage: python scripts/pack-media.py <certificate SHA-256 hex>. Requires cryptography.
"""
from pathlib import Path
from hashlib import sha256
from struct import pack
from secrets import token_bytes
import sys
from cryptography.hazmat.primitives.ciphers.aead import AESGCM

root = Path(__file__).resolve().parents[1]
src = root / 'private-media'
dest = root / 'shared/src/androidMain/assets/linxi.lxp'
files = sorted(p for p in src.rglob('*') if p.suffix in {'.png','.mp4','.ogg','.gif','.webp'} or p == src / 'voice/captions.json')
if not files:
    raise SystemExit('Missing private-media inputs')
cert = bytes.fromhex(sys.argv[1].replace(':', ''))
if len(cert) != 32:
    raise SystemExit('Expected a SHA-256 certificate fingerprint')
salt = token_bytes(16)
aes = AESGCM(sha256(cert + salt).digest())
def seal(name, clear):
    nonce = token_bytes(12)
    return nonce + aes.encrypt(nonce, clear, name)
dest.parent.mkdir(parents=True,exist_ok=True)
tmp = dest.with_suffix('.lxp.tmp')
with tmp.open('wb') as out:
    out.write(b'LXP1' + salt + bytes(4))
    index = bytearray(pack('>I',len(files)))
    for source in files:
        name = source.relative_to(src).as_posix().encode('ascii')
        data = seal(name,source.read_bytes())
        index += pack('>H',len(name)) + name + pack('>II',out.tell(),len(data))
        out.write(data)
    offset = out.tell()
    out.write(seal(b'index',bytes(index)))
    out.seek(20)
    out.write(pack('>I',offset))
tmp.replace(dest)
print(f'{len(files)} items packed, {dest.stat().st_size:,} bytes')
