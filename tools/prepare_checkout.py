#!/usr/bin/env python3
"""Restore exact upstream gitlinks from the source ZIP; fetch them only on request.

The archive intentionally carries no .git directory, dependency checkout, model,
APK or signing key. `register` stages the seven original gitlinks, not files.
`dependencies` downloads those exact submodules and LFS objects for local builds.
"""
import argparse
import hashlib
import json
import os
from pathlib import Path
import subprocess
import tempfile

ROOT = Path(__file__).resolve().parents[1]
LOCK = json.loads((ROOT / 'tools/dependencies.lock.json').read_text(encoding='utf-8'))


def git(*args, capture=False, env=None):
    result = subprocess.run(['git', *args], cwd=ROOT, check=True, text=True,
                            stdout=subprocess.PIPE if capture else None, env=env)
    return result.stdout.strip() if capture else None


def verify_root():
    if Path(git('rev-parse', '--show-toplevel', capture=True)).resolve() != ROOT:
        raise RuntimeError('Run this script from a Git checkout of this project, not a parent repository.')


def validate_module(dep):
    path, commit, url = dep['path'], dep['commit'], dep['url']
    if git('config', '-f', '.gitmodules', '--get', f'submodule.{path}.path', capture=True) != path:
        raise RuntimeError(f'Unexpected .gitmodules path: {path}')
    if git('config', '-f', '.gitmodules', '--get', f'submodule.{path}.url', capture=True) != url:
        raise RuntimeError(f'Unexpected .gitmodules URL: {path}')
    return f'160000 {commit} 0\t{path}'


def register():
    # Preflight every module before modifying the index. Never replace normal tracked files.
    for dep in LOCK['submodules']:
        expected = validate_module(dep)
        existing = git('ls-files', '--stage', '--', dep['path'], capture=True)
        if existing and existing != expected:
            raise RuntimeError(f'Conflicting tracked files or commit at {dep["path"]}; inspect before proceeding.')
        dest = ROOT / dep['path']
        if dest.exists() and (not dest.is_dir() or (any(dest.iterdir()) and not existing)):
            raise RuntimeError(f'Destination is not an empty directory: {dep["path"]}; refusing to overwrite.')
    for dep in LOCK['submodules']:
        git('update-index', '--add', '--cacheinfo', f'160000,{dep["commit"]},{dep["path"]}')
        print(f'Registered {dep["path"]} @ {dep["commit"]}')
    print('All seven pinned gitlinks staged. No dependency downloaded; now commit and push.')


def fetch_debug_keystore():
    # This is FUTO's publicly shared development key, NOT the APK's signing key.
    info = LOCK['upstream_public_debug_keystore']
    target = ROOT / info['path']
    def matches(path):
        return hashlib.sha256(path.read_bytes()).hexdigest() == info['sha256']
    if target.exists():
        if not target.is_file() or not matches(target):
            raise RuntimeError(f'{info["path"]} exists but is not the pinned public upstream debug keystore; refusing to replace it.')
        return
    with tempfile.TemporaryDirectory(dir=target.parent) as temp:
        downloaded = Path(temp) / 'upstream-debug.keystore'
        subprocess.run(['curl', '--fail', '--location', '--silent', '--show-error', '--max-time', '90',
                        info['url'], '--output', str(downloaded)], check=True)
        if not matches(downloaded):
            raise RuntimeError('Unexpected upstream debug keystore checksum; download discarded.')
        downloaded.replace(target)
    print('Restored the public upstream debug keystore locally (ignored by Git).')


def dependencies():
    for dep in LOCK['submodules']:
        expected = validate_module(dep)
        if git('ls-files', '--stage', '--', dep['path'], capture=True) != expected:
            raise RuntimeError(f'Missing or changed gitlink: {dep["path"]}. Run register on a fresh source ZIP checkout first.')
    git('lfs', 'version')
    env = dict(os.environ, GIT_LFS_SKIP_SMUDGE='1')
    git('submodule', 'update', '--init', '--recursive', env=env)
    git('submodule', 'foreach', '--recursive', 'git lfs pull')
    for dep in LOCK['submodules']:
        actual = git('-C', dep['path'], 'rev-parse', 'HEAD', capture=True)
        if actual != dep['commit']:
            raise RuntimeError(f'Dependency {dep["path"]} checkout differs from the pinned revision.')
    fetch_debug_keystore()
    print('Pinned dependencies are ready for a local Gradle build.')


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument('command', choices=['register', 'dependencies'], help='Stage exact Git submodule links, or fetch build dependencies.')
    args = p.parse_args()
    verify_root()
    {'register': register, 'dependencies': dependencies}[args.command]()


if __name__ == '__main__':
    main()
