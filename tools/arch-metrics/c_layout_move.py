#!/usr/bin/env python3
"""모듈을 기능 패키지 배치(C)로 옮긴다. 클래스를 어느 기능 패키지에 둘지는 배치 표 파일이 정한다.

사용: python3 tools/arch-metrics/c_layout_move.py 배치표 패키지...
패키지는 `com.moewadeul` 아래 경로다(예: `notification`, `common/image`). 운영·테스트 소스에서 그 아래 Java 파일은
모두 배치 표에 있거나 `keep`에 있어야 한다. 표에 있는데 찾지 못한 이름이 있어도 멈춘다.

배치 표 형식:

    # 주석
    keep: ImageView
    notification.inbox:
        NotificationController NotificationResponse
        NotificationControllerTest

`<패키지>:` 다음 줄부터 다음 `<패키지>:`까지가 그 패키지로 옮길 단순 이름이다. 이름은 클래스이거나, 클래스가 없는
매퍼 XML namespace(공유 SQL 조각)다.

하는 일: `git mv`, package 줄, Java·매퍼 XML의 전체 이름 문자열, 같은 패키지가 되거나 갈라지는 클래스의 import,
namespace가 바뀐 매퍼 XML을 `mapper/<모듈>/<기능>/`으로 옮기기, 소스 경로를 읽는 도구(`PATH_READERS`)의 경로 문자열.
포맷은 `./gradlew spotlessApply`에 맡긴다. package-private 전환은 `PackageOnly.java`와 `make_package_private.py`로 한다.
"""
import argparse
import re
import subprocess
import sys
from pathlib import Path

ROOT = "com.moewadeul"
BACKEND = "backend"
SOURCE_DIRS = ["src/main/java", "src/test/java"]
MAPPER_DIR = "src/main/resources/mapper"
# 소스 파일 경로를 열어 읽는 도구다. 지난 결과 기록과 경로 규칙을 시험하는 테스트의 예시 경로는 바꾸지 않는다.
PATH_READERS = ["tools/ai-harness/eval/seed_eval.py", "tools/ai-harness/query_plan_check.py"]

HEADER = re.compile(r"^([\w.]+):\s*(.*)$")
IMPORT = re.compile(r"^import (static )?([\w.]+?)(?:\.\*)?;\n", re.M)
PACKAGE = re.compile(r"^package ([\w.]+);", re.M)
TOKEN = re.compile(r"\b[A-Z]\w*\b")
STRING_OR_COMMENT = re.compile(r'"(?:\\.|[^"\\])*"|//[^\n]*|/\*.*?\*/', re.S)
NAMESPACE = re.compile(r'<mapper namespace="([\w.]+)"')


def read_map(path):
    placement, keep, current = {}, set(), None
    for number, raw in enumerate(Path(path).read_text(encoding="utf-8").splitlines(), 1):
        line = raw.split("#", 1)[0].strip()
        if not line:
            continue
        header = HEADER.match(line)
        if header and not raw[0].isspace():
            key, rest = header.groups()
            if key == "keep":
                keep.update(rest.split())
                current = None
                continue
            current = key
            names = rest.split()
        elif current is None:
            sys.exit(f"{path}:{number}: 패키지 줄 없이 이름이 나왔다")
        else:
            names = line.split()
        for name in names:
            if name in placement or name in keep:
                sys.exit(f"{path}:{number}: {name}이(가) 두 번 나온다")
            placement[name] = current
    return placement, keep


def fqcn(src_root, path):
    return ".".join(path.relative_to(src_root).with_suffix("").parts)


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("map")
    parser.add_argument("packages", nargs="+")
    parser.add_argument("--repo", default=".")
    args = parser.parse_args()

    repo = Path(args.repo).resolve()
    backend = repo / BACKEND
    src_roots = [backend / d for d in SOURCE_DIRS]
    mapper_root = backend / MAPPER_DIR
    placement, keep = read_map(args.map)

    def git(*cmd):
        subprocess.run(["git", "-C", str(repo), *cmd], check=True)

    moves, renames = {}, {}
    for src_root in src_roots:
        base = src_root / ROOT.replace(".", "/")
        for package in args.packages:
            for path in sorted((base / package).rglob("*.java")):
                name = path.stem
                if name in keep:
                    continue
                if name not in placement:
                    sys.exit(f"배치 표에 없음: {path.relative_to(repo)}")
                target = f"{ROOT}.{placement[name]}"
                moves[path] = src_root / target.replace(".", "/") / path.name
                renames[fqcn(src_root, path)] = f"{target}.{name}"

    new_package_of = {new.rsplit(".", 1)[1]: new.rsplit(".", 1)[0] for new in renames.values()}
    old_package_of = {old.rsplit(".", 1)[1]: old.rsplit(".", 1)[0] for old in renames}
    old_packages = {old.rsplit(".", 1)[0] for old in renames}
    for xml in sorted(mapper_root.rglob("*.xml")):
        namespace = NAMESPACE.search(xml.read_text(encoding="utf-8"))
        if namespace is None or namespace.group(1) in renames:
            continue
        package, name = namespace.group(1).rsplit(".", 1)
        if package in old_packages and name in placement:
            renames[namespace.group(1)] = f"{ROOT}.{placement[name]}.{name}"

    missing = set(placement) - {old.rsplit(".", 1)[1] for old in renames}
    if missing:
        sys.exit(f"배치 표에 있지만 찾지 못함: {sorted(missing)}")

    for old, new in moves.items():
        new.parent.mkdir(parents=True, exist_ok=True)
        git("mv", str(old), str(new))

    pattern = re.compile(
        r"(?<![\w.])(" + "|".join(re.escape(k) for k in sorted(renames, key=len, reverse=True)) + r")(?!\w)"
    )

    def rewrite_fqcns(text):
        return pattern.sub(lambda m: renames[m.group(1)], text)

    # 같은 패키지라 import 없이 쓰던 이름만 새 import가 필요하다. 다른 패키지의 같은 이름(중첩 타입 등)은 원래 이 클래스가 아니다.
    def fix_imports(text, own_package, old_own_package, own_name):
        imports = IMPORT.findall(text)
        imported_simple = {target.rsplit(".", 1)[1] for static, target in imports if not static}

        def keep_import(m):
            static, target = m.group(1), m.group(2)
            if not static and target.rsplit(".", 1)[0] == own_package:
                return ""
            return m.group(0)

        text = IMPORT.sub(keep_import, text)
        body = STRING_OR_COMMENT.sub(" ", IMPORT.sub("", PACKAGE.sub("", text)))
        needed = sorted(
            {
                f"{new_package_of[t]}.{t}"
                for t in TOKEN.findall(body)
                if t in new_package_of
                and t != own_name
                and old_package_of[t] == old_own_package
                and new_package_of[t] != own_package
                and t not in imported_simple
            }
        )
        if needed:
            m = PACKAGE.search(text)
            insert = "".join(f"import {n};\n" for n in needed)
            text = text[: m.end()] + "\n\n" + insert + text[m.end():].lstrip("\n")
        return text

    moved = set(moves.values())
    for src_root in src_roots:
        for path in src_root.rglob("*.java"):
            text = path.read_text(encoding="utf-8")
            new = rewrite_fqcns(text)
            match = PACKAGE.search(text)
            old_own_package = match.group(1) if match else ""
            own_package = old_own_package
            if path in moved:
                own_package = fqcn(src_root, path).rsplit(".", 1)[0]
                new = PACKAGE.sub(f"package {own_package};", new, count=1)
            if path in moved or own_package in old_packages or new != text:
                new = fix_imports(new, own_package, old_own_package, path.stem)
            if new != text:
                path.write_text(new, encoding="utf-8")

    path_renames = {old.relative_to(repo).as_posix(): new.relative_to(repo).as_posix() for old, new in moves.items()}
    moved_xml = 0
    for xml in sorted(mapper_root.rglob("*.xml")):
        text = xml.read_text(encoding="utf-8")
        new = rewrite_fqcns(text)
        if new != text:
            xml.write_text(new, encoding="utf-8")
        namespace = NAMESPACE.search(new)
        if namespace is None or namespace.group(1) not in renames.values():
            continue
        package = namespace.group(1).rsplit(".", 1)[0]
        target = mapper_root / package.removeprefix(f"{ROOT}.").replace(".", "/") / xml.name
        if target != xml:
            target.parent.mkdir(parents=True, exist_ok=True)
            git("mv", str(xml), str(target))
            path_renames[xml.relative_to(repo).as_posix()] = target.relative_to(repo).as_posix()
            moved_xml += 1

    for name in PATH_READERS:
        path = repo / name
        text = path.read_text(encoding="utf-8")
        new = text
        for old, newp in path_renames.items():
            new = new.replace(old, newp)
        if new != text:
            path.write_text(new, encoding="utf-8")

    print(f"Java {len(moves)}개, 매퍼 XML {moved_xml}개를 옮겼다")
    return 0


if __name__ == "__main__":
    sys.exit(main())
