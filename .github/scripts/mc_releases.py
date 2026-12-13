"""Official release inputs, pinned to Mojang client and Fabric intermediary-v2 artifact SHA-1s."""
from __future__ import annotations

import hashlib
import os
import tempfile
import urllib.request
import zipfile
from pathlib import Path

# release -> (built JAR suffix, piston-meta downloads.client.sha1, Fabric Maven v2.jar.sha1)
RELEASES = {
    '1.21':    ('1.21.1', '0e9a07b9bb3390602f977073aa12884a4ce12431', '0a7998a56cead9f3f43bb3bdded792427f3e2a4e'),
    '1.21.1':  ('1.21.1', '30c73b1c5da787909b2f73340419fdf13b9def88', '9ce486577f40c5ed70b243b4a513bdf5dcf2cc7f'),
    '1.21.2':  ('1.21.3', 'c7ac2d0d86f4ca416cab9064ff8a281852ad0c7b', '222f069b8949eb679cfb12eba201a60487974577'),
    '1.21.3':  ('1.21.3', '6f67d19b4467240639cb2c368ffd4b94ba889705', '010a2f455a56665f2140a70342e6adffb6a289d1'),
    '1.21.4':  ('1.21.4', 'a7e5a6024bfd3cd614625aa05629adf760020304', '644745e4e54d7277cb9e89319d4c5a041ba1acf8'),
    '1.21.5':  ('1.21.5', 'b88808bbb3da8d9f453694b5d8f74a3396f1a533', '8204b54acf51aacaf3bbaed2b1a49af1dc5ac95c'),
    '1.21.6':  ('1.21.8', '740a125b83dd3447feaa3c5e891ead7fbb21ae28', '22a0c6781ab72c159a997c70abbbe2bfe896147f'),
    '1.21.7':  ('1.21.8', 'a2db1ea98c37b2d00c83f6867fb8bb581a593e07', '1d164c1a9d57a89ad7ab26e110f6ea3c39ffb9c4'),
    '1.21.8':  ('1.21.8', 'a19d9badbea944a4369fd0059e53bf7286597576', '72da29ed97d2b4357653359b884f42426846f31a'),
    '1.21.9':  ('1.21.10', 'ce92fd8d1b2460c41ceda07ae7b3fe863a80d045', '7ba08c3e297bfd341d30ce5a1f1fe2fa2fde46fb'),
    '1.21.10': ('1.21.10', 'd3bdf582a7fa723ce199f3665588dcfe6bf9aca8', 'e802e9d8590537ee8a2aea3de704a2dd6cdb19c7'),
    '1.21.11': ('1.21.11', 'ba2df812c2d12e0219c489c4cd9a5e1f0760f5bd', '016a84fabebbbfaf4950abe072f6d3653090430a'),
    '26.1':    ('26.1', '191771837687b766537a8c4607cb6fad79c533a1', None),
    '26.1.1':  ('26.1', '377031a9e733ba8ab4d355959a8f6fb8eb707556', None),
    '26.1.2':  ('26.1', '4e618f09a0c649dde3fdf829df443ce0b8831e65', None),
    '26.2':    ('26.2', '2dc72797acbc1b63fc16a11c4ac393605f453754', None),
    '26.3':    ('26.3', 'e877b6a07acd633fb3bb475002175cec036e7b87', None),
}


def verified(path: Path, digest: str) -> Path:
    if hashlib.sha1(path.read_bytes()).hexdigest() != digest:
        raise ValueError(f"SHA-1 mismatch: {path}")
    return path


def artifact(local: Path, cached: Path, digest: str, url: str, download: bool) -> Path:
    for path in (local, cached):
        if path.is_file():
            return verified(path, digest)
    if not download:
        raise FileNotFoundError(local)
    local.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.NamedTemporaryFile(dir=local.parent, delete=False) as handle:
        tmp = Path(handle.name)
    try:
        with urllib.request.urlopen(url, timeout=90) as response:
            tmp.write_bytes(response.read())
        verified(tmp, digest).replace(local)
    finally:
        tmp.unlink(missing_ok=True)
    return local


def inputs(version: str, cache: Path, download: bool) -> tuple[Path, bytes | None]:
    _, sha, tiny_sha = RELEASES[version]
    gradle = Path(os.environ.get('GRADLE_USER_HOME', Path.home() / '.gradle')) / 'caches'
    client = artifact(cache / version / 'minecraft-client.jar',
                      gradle / 'fabric-loom' / version / 'minecraft-client.jar', sha,
                      f'https://piston-data.mojang.com/v1/objects/{sha}/client.jar', download)
    if not tiny_sha:
        return client, None
    name = f'intermediary-{version}-v2.jar'
    mappings = artifact(cache / version / name,
                        gradle / 'modules-2/files-2.1/net.fabricmc/intermediary' / version / tiny_sha / name,
                        tiny_sha, f'https://maven.fabricmc.net/net/fabricmc/intermediary/{version}/{name}', download)
    with zipfile.ZipFile(mappings) as zf:
        return client, zf.read('mappings/mappings.tiny')

if __name__ == '__main__':
    import argparse

    parser = argparse.ArgumentParser(description='Pre-fetch missing official client audit inputs.')
    parser.add_argument('--cache-dir', type=Path, default=Path('build/mc-audit'))
    args = parser.parse_args()
    for release in RELEASES:
        path, tiny = inputs(release, args.cache_dir, True)
        print(f'{release}: verified {path}' + (' + intermediary' if tiny else ''))
