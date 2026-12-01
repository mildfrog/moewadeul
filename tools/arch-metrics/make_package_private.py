#!/usr/bin/env python3
"""PackageOnly.java가 FREE로 낸 클래스의 선언에서 최상위 `public`만 지운다.

사용: java ... PackageOnly.java ... | python3 tools/arch-metrics/make_package_private.py [--root backend/src/main/java]
멤버의 public은 건드리지 않는다. 클래스 접근 범위가 이미 멤버 범위를 막고, 인터페이스 구현 메서드의 public은 지우면 컴파일이 깨진다.
"""
import argparse
import re
import sys
from pathlib import Path

DECL = (
    r"^public (?=(?:(?:final|abstract|sealed|non-sealed|strictfp)\s+)*"
    r"(?:class|interface|enum|record|@interface)\s+{name}\b)"
)


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--root", default="backend/src/main/java")
    args = parser.parse_args()
    changed = 0
    for line in sys.stdin:
        if not line.startswith("FREE\t"):
            continue
        fqn = line.split("\t")[1]
        path = Path(args.root, *fqn.split(".")).with_suffix(".java")
        simple = fqn.rsplit(".", 1)[1]
        text = path.read_text(encoding="utf-8")
        new, n = re.subn(DECL.format(name=re.escape(simple)), "", text, count=1, flags=re.MULTILINE)
        if n != 1:
            print(f"선언을 찾지 못함: {fqn}", file=sys.stderr)
            return 1
        path.write_text(new, encoding="utf-8")
        changed += 1
    print(f"{changed}개 클래스에서 public을 지웠다")
    return 0


if __name__ == "__main__":
    sys.exit(main())
