"""git 이력에서 모듈이 함께 바뀐 정도를 센다.

사용:
  python3 tools/arch-metrics/cochange.py                        # 전체 표와 fix/feat/perf 표
  python3 tools/arch-metrics/cochange.py --pair community memory # 한 쌍의 조건부 비율과 전후 비교
옵션: --repo 경로, --rev 리비전(기본 HEAD), --types fix,feat,perf, --max-units 8, --split 2026-10-30, --top 30

단위는 최상위 패키지(모듈)와 common.<하위 패키지>다. 옛 패키지 pitchmap 경로도 같은 모듈로 센다.
단위 수가 --max-units 이상인 커밋(대량 이동, 일괄 치환)은 빼고 센다.
"""

import argparse
import collections
import itertools
import re
import subprocess
from pathlib import Path

JAVA = re.compile(r"src/main/java/com/(?:moewadeul|pitchmap)/([a-z]+)(?:/([a-z]+))?/")
MAPPER = re.compile(r"src/main/resources/mapper/([a-z]+)(?:/([a-z]+))?/")


def unit_of(path):
    m = JAVA.search(path) or MAPPER.search(path)
    if not m:
        return None
    module, sub = m.group(1), m.group(2)
    if module == "common":
        return "common." + (sub or "_")
    return module


def read_commits(repo, rev):
    out = subprocess.run(
        ["git", "log", rev, "--no-merges", "--name-only", "--date=short",
         "--pretty=format:@@%h|%ad|%s"],
        capture_output=True, text=True, check=True, cwd=repo,
    ).stdout
    commits = []
    for line in out.splitlines():
        if line.startswith("@@"):
            h, d, s = line[2:].split("|", 2)
            commits.append({"hash": h, "date": d, "subject": s, "units": set()})
        elif line.strip() and commits:
            u = unit_of(line.strip())
            if u:
                commits[-1]["units"].add(u)
    return commits


def tally(commits):
    count = collections.Counter()
    pair = collections.Counter()
    for c in commits:
        for u in c["units"]:
            count[u] += 1
        for a, b in itertools.combinations(sorted(c["units"]), 2):
            pair[(a, b)] += 1
    return count, pair


def print_table(label, commits, top):
    count, pair = tally(commits)
    n = len(commits)
    print(f"\n== {label} (커밋 {n}개)")
    print("모듈별 변경 커밋 수:", ", ".join(f"{u}:{k}" for u, k in count.most_common(15)))
    print(f"{'A':18} {'B':18} {'함께':>4} {'P(B|A)':>7} {'P(A|B)':>7} {'lift':>5}")
    for (a, b), v in pair.most_common(top):
        if v < 5:
            break
        print(f"{a:18} {b:18} {v:4} {v / count[a]:7.2f} {v / count[b]:7.2f} {v * n / (count[a] * count[b]):5.1f}")


def rate(a, b, commits):
    base = [c for c in commits if a in c["units"]]
    both = sum(b in c["units"] for c in base)
    return both, len(base)


def print_pair(a, b, commits, split):
    print(f"\n== {a} / {b}")
    for label, subset in (
        ("전체", commits),
        (f"{split} 전", [c for c in commits if c["date"] < split]),
        (f"{split} 이후", [c for c in commits if c["date"] >= split]),
    ):
        for x, y in ((a, b), (b, a)):
            k, n = rate(x, y, subset)
            pct = f"{k / n:.0%}" if n else "-"
            print(f"{label:16} P({y}|{x}) = {k}/{n} = {pct}")


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--repo", default=".")
    parser.add_argument("--rev", default="HEAD")
    parser.add_argument("--types", default="fix,feat,perf")
    parser.add_argument("--max-units", type=int, default=8)
    parser.add_argument("--split", default="2026-10-30")
    parser.add_argument("--top", type=int, default=30)
    parser.add_argument("--pair", nargs=2, metavar=("A", "B"))
    args = parser.parse_args()

    repo = Path(args.repo)
    commits = read_commits(repo, args.rev)
    touching = [c for c in commits if c["units"]]
    kept = [c for c in touching if len(c["units"]) < args.max_units]
    print(f"커밋 {len(commits)}개(머지 제외), 운영 코드를 건드린 것 {len(touching)}개, "
          f"단위 {args.max_units}개 이상이라 뺀 것 {len(touching) - len(kept)}개, 분석 {len(kept)}개")

    types = tuple(args.types.split(","))
    typed = [c for c in kept if re.match(rf"({'|'.join(types)})\b", c["subject"])]

    if args.pair:
        a, b = args.pair
        print_pair(a, b, kept, args.split)
        print(f"\n[{args.types}만]")
        print_pair(a, b, typed, args.split)
        return

    print_table("모든 커밋", kept, args.top)
    print_table(f"{args.types} 커밋만", typed, args.top)


if __name__ == "__main__":
    main()
