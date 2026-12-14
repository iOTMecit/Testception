#!/usr/bin/env python3
"""Targeted, idempotent fix for universal-newline conversion in coverage source offsets.

This patches ONLY 2 fetch_text read branches and the independent audit JS read.
No tests/crawling are run. Each changed file is backed up before modification.
"""
from __future__ import annotations
import argparse
from pathlib import Path
from datetime import datetime, timezone
import shutil
import sys


def patch(path: Path, replacements: list[tuple[str,str]]) -> None:
    if not path.is_file():
        raise FileNotFoundError(f"Required file not found: {path}")
    data=path.read_bytes()
    # This source is Python text; reading bytes avoids universal newline normalization.
    original=data.decode('utf-8')
    modified=original
    changed=False
    for old,new in replacements:
        if old in modified:
            if modified.count(old)!=1:
                raise RuntimeError(f"Ambiguous original text in {path}: {old!r}")
            modified=modified.replace(old,new,1)
            changed=True
        elif new in modified:
            print(f"  already patched: {path.name}: {new.strip()[:75]}")
        else:
            raise RuntimeError(f"Neither expected old nor new line in {path}: {old!r}")
    if not changed:
        print(f"SKIP (already patched): {path}")
        return
    stamp=datetime.now(timezone.utc).strftime('%Y%m%dT%H%M%SZ')
    backup=path.with_name(path.name+f'.before-crlf-fix-{stamp}.bak')
    shutil.copy2(path,backup)
    path.write_bytes(modified.encode('utf-8'))
    print(f"PATCHED: {path}\nBACKUP: {backup}")


def main():
    arg=argparse.ArgumentParser(description=__doc__)
    arg.add_argument('--root',type=Path,default=Path('.'),help='Testception-github repo root')
    arg.add_argument('--app',default='retroboard')
    args=arg.parse_args();r=args.root.expanduser().resolve()
    pp=r/'dante'/'applications'/args.app/f'testsuite-{args.app}-selenium4'/'scripts'/'coverage_postprocessor.py'
    audit=r/'scripts'/'independent_sourcemap_audit.py'
    patch(pp,[
        ('return Path(location[7:]).read_text(encoding="utf-8")',
         'return Path(location[7:]).read_bytes().decode("utf-8")'),
        ('return path.read_text(encoding="utf-8")',
         'return path.read_bytes().decode("utf-8")'),
    ])
    patch(audit,[
        ("src=Path(script).read_text(encoding='utf-8')",
         "src=Path(script).read_bytes().decode('utf-8')"),
    ])
    print('DONE: JavaScript source line endings now preserved for local files.')

if __name__=='__main__':
    try:main()
    except (OSError,RuntimeError,ValueError) as e:
        print('ERROR:',e,file=sys.stderr)
        sys.exit(2)
