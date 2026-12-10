#!/usr/bin/env python3
"""Verify a locally supplied release using an independently pinned RSA trust key.
Manifest is ASCII: '<64 lowercase SHA256>  conductor-server-<version>.jar\n'.
No network operations. Verify private snapshots, then launch that exact copy.
"""
import argparse
import hashlib
import os
import re
import shutil
import stat
import subprocess
import sys
import tempfile
from pathlib import Path

VERSION = re.compile(r'[0-9]+\.[0-9]+\.[0-9]+(?:-[A-Za-z0-9.-]+)?\Z')
HEX = re.compile(r'[0-9a-f]{64}\Z')


def copy_regular(src, dst, limit):
    fd = os.open(src, os.O_RDONLY | os.O_NOFOLLOW | os.O_NONBLOCK)
    with os.fdopen(fd, 'rb') as f, open(dst, 'xb') as out:
        info = os.fstat(f.fileno())
        if not stat.S_ISREG(info.st_mode) or info.st_size > limit:
            raise ValueError('input is not a bounded regular file')
        n = 0
        while block := f.read(1024 * 1024):
            n += len(block)
            if n > limit:
                raise ValueError('input exceeded size limit')
            out.write(block)


def openssl(*args):
    result = subprocess.run(['openssl', *map(str, args)], check=True, stdout=subprocess.PIPE, stderr=subprocess.PIPE, timeout=30)
    return result.stdout


def digest(path):
    with path.open('rb') as f:
        return hashlib.file_digest(f, 'sha256').hexdigest()


def verify(args, tmp):
    if not VERSION.fullmatch(args.version) or not HEX.fullmatch(args.key_sha256) or not 1 <= args.port <= 65535:
        raise ValueError('invalid version, trusted key fingerprint, or port')
    name = f'conductor-server-{args.version}.jar'
    if args.jar.name != name:
        raise ValueError('artifact name does not match pinned version')
    jar, manifest, signature, key = (tmp / x for x in (name, 'manifest', 'signature', 'key.pem'))
    for src, dst, limit in [(args.jar, jar, 2 * 1024**3), (args.manifest, manifest, 4096),
                            (args.signature, signature, 8192), (args.public_key, key, 16384)]:
        copy_regular(src, dst, limit)
    der = openssl('pkey', '-pubin', '-in', key, '-outform', 'DER')
    if hashlib.sha256(der).hexdigest() != args.key_sha256:
        raise ValueError('release signing key fingerprint mismatch')
    openssl('dgst', '-sha256', '-verify', key, '-signature', signature, manifest)
    expected = manifest.read_text(encoding='ascii')
    if expected != f'{digest(jar)}  {name}\n':
        raise ValueError('signed release manifest does not match exact artifact')
    return jar


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--version', required=True)
    parser.add_argument('--jar', type=Path, required=True)
    parser.add_argument('--manifest', type=Path, required=True)
    parser.add_argument('--signature', type=Path, required=True)
    parser.add_argument('--public-key', type=Path, required=True)
    parser.add_argument('--key-sha256', required=True, help='independently obtained trusted public key DER SHA256')
    parser.add_argument('--port', type=int, default=8080)
    parser.add_argument('--verify-only', action='store_true')
    args = parser.parse_args()
    os.umask(0o077)
    try:
        with tempfile.TemporaryDirectory(prefix='conductor-verified-') as name:
            jar = verify(args, Path(name))
            print('Release signature and artifact digest verified.', flush=True)
            if args.verify_only:
                return 0
            # Administrator-controlled PATH and JVM environment are part of the trust boundary.
            # Bind to loopback; deploy a separately reviewed TLS boundary for remote access.
            return subprocess.run(['java', '-jar', str(jar), '--server.address=127.0.0.1', f'--server.port={args.port}'], check=False).returncode
    except (OSError, ValueError, UnicodeError, subprocess.SubprocessError) as e:
        print(f'Release verification failed ({type(e).__name__})', file=sys.stderr)
        return 1

if __name__ == '__main__':
    raise SystemExit(main())
