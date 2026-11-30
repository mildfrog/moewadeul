"""Gradle 테스트 결과 XML에서 클래스별 실행 시간과 Spring 컨텍스트 기동을 센다.

사용: python3 tools/arch-metrics/test_times.py <test-results 폴더> [--top N] [--json 파일]
폴더는 backend/build/test-results 또는 CI test-reports 아티팩트를 푼 곳이다. 하위 폴더 이름(test, integrationTest 등)이 태스크 이름이 된다.
"""

import argparse
import json
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

STARTED = re.compile(r"Started \S+ in ([0-9.]+) seconds")


def read_suites(root: Path):
    for xml in sorted(root.rglob("TEST-*.xml")):
        task = xml.parent.relative_to(root).as_posix() or "."
        suite = ET.parse(xml).getroot()
        out = (suite.findtext("system-out") or "") + (suite.findtext("system-err") or "")
        starts = [float(s) for s in STARTED.findall(out)]
        yield {
            "task": task,
            "class": suite.get("name"),
            "tests": int(suite.get("tests", 0)),
            "skipped": int(suite.get("skipped", 0)),
            "failures": int(suite.get("failures", 0)) + int(suite.get("errors", 0)),
            "seconds": float(suite.get("time", 0)),
            "timestamp": suite.get("timestamp"),
            "hostname": suite.get("hostname"),
            "context_starts": starts,
        }


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("results", type=Path)
    parser.add_argument("--top", type=int, default=12)
    parser.add_argument("--json", type=Path)
    args = parser.parse_args()

    suites = list(read_suites(args.results))
    if not suites:
        sys.exit(f"{args.results} 아래에 TEST-*.xml이 없다")

    for task in sorted({s["task"] for s in suites}):
        rows = [s for s in suites if s["task"] == task]
        starts = [t for s in rows for t in s["context_starts"]]
        total = sum(s["seconds"] for s in rows)
        print(f"== {task}")
        print(f"  클래스 {len(rows)}개, 테스트 {sum(s['tests'] for s in rows)}개(건너뜀 {sum(s['skipped'] for s in rows)}, 실패 {sum(s['failures'] for s in rows)})")
        print(f"  클래스 시간 합 {total / 60:.1f}분")
        print(f"  컨텍스트 기동 {len(starts)}회, {sum(starts):.0f}초")
        slow = sorted(rows, key=lambda s: -s["seconds"])
        over10 = [s for s in slow if s["seconds"] > 10]
        print(f"  10초 넘는 클래스 {len(over10)}개, 합 {sum(s['seconds'] for s in over10) / 60:.1f}분")
        for s in slow[: args.top]:
            boot = f", 기동 {sum(s['context_starts']):.1f}초" if s["context_starts"] else ""
            print(f"    {s['seconds']:6.1f}초  {s['class'].rsplit('.', 1)[-1]}{boot}")

    if args.json:
        args.json.write_text(json.dumps(suites, ensure_ascii=False, indent=1))


if __name__ == "__main__":
    main()
