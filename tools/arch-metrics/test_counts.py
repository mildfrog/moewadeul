"""테스트 파일별 @Test 수와 assertThat 수를 두 리비전에서 세어 비교한다.

사용: python3 tools/arch-metrics/test_counts.py [--base origin/develop] [--head HEAD] [--repo 경로]
세는 방법
- @Test: `@Test`, `@ParameterizedTest`, `@RepeatedTest`, `@TestFactory` 애너테이션 수
- assertThat: `assertThat(` 호출 수(`assertThatThrownBy` 같은 다른 이름은 따로 세지 않는다)
- 대상: backend/src/test/java 아래 .java 파일. 줄 주석과 블록 주석은 세지 않고, 문자열 리터럴 안의 `//`나 `/*`는 주석으로 보지 않는다.
- 파일이 이름 그대로 있어야 비교한다. 없어졌거나 새로 생긴 파일은 따로 낸다.
- 변경·삭제된 파일, 또는 @Test나 assertThat이 하나라도 있는 새 파일이 있으면 종료 코드 1로 끝난다. 테스트가 없는 새 파일(빌더 같은 지원 코드)은 목록에만 올린다.
- 리팩터링 전후로 테스트가 줄거나 늘지 않았는지 보는 데 쓴다.
"""

import argparse
import re
import subprocess
import sys
from pathlib import Path

TEST_ROOT = "backend/src/test/java"
TEST_ANNOTATION = re.compile(r"@(?:Test|ParameterizedTest|RepeatedTest|TestFactory)\b")
ASSERT_THAT = re.compile(r"\bassertThat\(")
SOURCE_TOKEN = re.compile(
    r'"""[\s\S]*?"""|"(?:\\.|[^"\\\n])*"|\'(?:\\.|[^\'\\\n])*\'|/\*[\s\S]*?\*/|//[^\n]*'
)


def git(repo, *args):
    return subprocess.run(
        ["git", *args], capture_output=True, check=True, cwd=repo
    ).stdout.decode("utf-8", errors="replace")


def count_text(text):
    code = SOURCE_TOKEN.sub(lambda m: m.group(0) if m.group(0)[0] in "\"'" else "", text)
    return len(TEST_ANNOTATION.findall(code)), len(ASSERT_THAT.findall(code))


def counts_at(repo, rev):
    names = git(repo, "ls-tree", "-r", "--name-only", rev, "--", TEST_ROOT).split("\n")
    result = {}
    for name in names:
        if name.endswith(".java"):
            result[name] = count_text(git(repo, "show", f"{rev}:{name}"))
    return result


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--repo", type=Path, default=Path("."))
    parser.add_argument("--base", default="origin/develop")
    parser.add_argument("--head", default="HEAD")
    args = parser.parse_args()
    repo = args.repo.resolve()

    base = counts_at(repo, args.base)
    head = counts_at(repo, args.head)

    changed = []
    for name in sorted(base.keys() & head.keys()):
        if base[name] != head[name]:
            changed.append((name, base[name], head[name]))
    removed = sorted(base.keys() - head.keys())
    added = sorted(head.keys() - base.keys())

    total_base = tuple(map(sum, zip(*base.values()))) or (0, 0)
    total_head = tuple(map(sum, zip(*head.values()))) or (0, 0)
    print(f"기준 {args.base}: 파일 {len(base)}개, @Test {total_base[0]}, assertThat {total_base[1]}")
    print(f"비교 {args.head}: 파일 {len(head)}개, @Test {total_head[0]}, assertThat {total_head[1]}")

    for name, before, after in changed:
        print(f"변경 {name}: @Test {before[0]} -> {after[0]}, assertThat {before[1]} -> {after[1]}")
    for name in removed:
        print(f"삭제 {name}: @Test {base[name][0]}, assertThat {base[name][1]}")
    for name in added:
        print(f"추가 {name}: @Test {head[name][0]}, assertThat {head[name][1]}")

    added_with_tests = [name for name in added if head[name] != (0, 0)]
    if changed or removed or added_with_tests:
        print(f"차이 있음: 변경 {len(changed)}, 삭제 {len(removed)}, 테스트가 있는 추가 {len(added_with_tests)}")
        sys.exit(1)
    print("기존 파일의 @Test 수와 assertThat 수가 모두 같다.")


if __name__ == "__main__":
    main()
