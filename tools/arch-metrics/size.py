"""테스트 코드와 손으로 쓴 API 타입의 크기 지표를 센다.

사용: python3 tools/arch-metrics/size.py [--repo 경로]
세는 방법
- 테스트 Java 줄 수: backend/src/test/java 아래 git이 추적하는 모든 파일의 줄 수 합
- private 픽스처 메서드: 같은 폴더에서 `private [static] 타입 (create|insert|save|given|seed)대문자...(` 꼴 선언 수
- 날 SQL INSERT: 같은 폴더에서 `INSERT INTO` 등장 횟수와 그 파일 수
- 손으로 쓴 API 타입 줄 수: frontend/src/api/types 아래 git이 추적하는 파일의 줄 수 합
"""

import argparse
import re
import subprocess
from pathlib import Path

FIXTURE = re.compile(r"private (?:static )?[A-Za-z<>]+ (?:create|insert|save|given|seed)[A-Z][A-Za-z]*\(")
INSERT = re.compile(r"INSERT INTO")


def tracked(repo, folder):
    out = subprocess.run(
        ["git", "ls-files", "-z", "--", folder],
        capture_output=True, text=True, check=True, cwd=repo,
    ).stdout
    return [repo / p for p in out.split("\0") if p]


def read(path):
    with open(path, encoding="utf-8", errors="replace") as f:
        return f.read()


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--repo", type=Path, default=Path("."))
    args = parser.parse_args()
    repo = args.repo.resolve()

    tests = tracked(repo, "backend/src/test/java")
    lines = fixtures = inserts = insert_files = 0
    for path in tests:
        text = read(path)
        lines += text.count("\n")
        fixtures += len(FIXTURE.findall(text))
        n = len(INSERT.findall(text))
        inserts += n
        insert_files += n > 0

    types = tracked(repo, "frontend/src/api/types")
    type_lines = sum(read(p).count("\n") for p in types)

    print(f"테스트 Java 파일 {len(tests)}개, 줄 수 {lines:,}")
    print(f"private 픽스처 메서드 {fixtures}개")
    print(f"날 SQL INSERT {inserts}번, 파일 {insert_files}개")
    print(f"손으로 쓴 API 타입 파일 {len(types)}개, 줄 수 {type_lines:,}")


if __name__ == "__main__":
    main()
