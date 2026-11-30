#!/usr/bin/env python3
"""운영 코드 패키지의 최상위 클래스 수와 그중 public 수를 센다.

사용: python3 tools/arch-metrics/public_count.py [--rev REV] 패키지...
패키지는 `com.moewadeul` 아래 경로다(예: `content`, `common/image`). `--rev`를 주면 작업 트리 대신 그 리비전을 읽는다.
"""
import argparse
import re
import subprocess
import sys
from pathlib import Path

BASE = "backend/src/main/java/com/moewadeul"
DECL = re.compile(
    r"^(public\s+)?(?:(?:final|abstract|sealed|non-sealed|strictfp)\s+)*"
    r"(?:class|interface|enum|record|@interface)\s+(\w+)",
    re.M,
)


def sources(rev, package):
    if rev is None:
        for path in sorted(Path(BASE, package).rglob("*.java")):
            yield path.as_posix(), path.read_text(encoding="utf-8")
        return
    listing = subprocess.run(
        ["git", "ls-tree", "-r", "--name-only", rev, f"{BASE}/{package}/"],
        capture_output=True, text=True, check=True,
    ).stdout.split()
    for name in sorted(n for n in listing if n.endswith(".java")):
        text = subprocess.run(["git", "show", f"{rev}:{name}"], capture_output=True, text=True, check=True).stdout
        yield name, text


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--rev")
    parser.add_argument("packages", nargs="+")
    args = parser.parse_args()
    total = public = 0
    for package in args.packages:
        for name, text in sources(args.rev, package):
            stem = Path(name).stem
            if stem == "package-info":
                continue
            match = next((m for m in DECL.finditer(text) if m.group(2) == stem), None)
            if match is None:
                print(f"선언을 찾지 못함: {name}", file=sys.stderr)
                return 1
            total += 1
            public += bool(match.group(1))
    print(f"최상위 {total}개, public {public}개({public / total:.1%})")
    return 0


if __name__ == "__main__":
    sys.exit(main())
