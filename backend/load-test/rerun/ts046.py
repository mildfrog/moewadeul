#!/usr/bin/env python3
"""TS-046: 공개 글 목록 첫 쪽을 VU별로 2분씩 부르고 p95, 처리량, MySQL CPU, 요청당 문장 CPU를 잰다.

사용: withlock.sh python3 ts046.py <APP_TAG> <before|after> <VU...>
before는 V58 전 인덱스(FK가 만든 fk_community_comment_post만), after는 V58의 두 인덱스로 바꾼 뒤 잰다. 데이터는 seed/community.sql 모양이다.
VU마다 워밍업 1회 뒤 3회 돌고, 3회 앞뒤로 문장별 CPU(events_statements_cpu)를 떠서 요청당 값을 낸다. 디스크 읽기 제한을 건다.
결과는 results/$LT_GROUP/runs/ts046-<side><LT_SUFFIX>/vu<N>/summary.json. 그 VU의 summary.json이 있으면 건너뛴다.
"""
import json, os, subprocess as sp, sys, time

import lt

TAG, SIDE, VUS = sys.argv[1], sys.argv[2], [int(v) for v in sys.argv[3:]]
assert SIDE in ("before", "after"), SIDE
PATH = "/api/community/posts"


def has_index(name):
    return lt.sql(f"SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema = DATABASE() AND table_name = 'community_comment' AND index_name = '{name}'") != "0"


def set_indexes():
    if SIDE == "before":
        if not has_index("fk_community_comment_post"):
            lt.sql("CREATE INDEX fk_community_comment_post ON community_comment (post_id)")
        for n in ("idx_community_comment_post_status", "idx_community_comment_post_parent"):
            if has_index(n):
                lt.sql(f"DROP INDEX {n} ON community_comment")
    else:
        if not has_index("idx_community_comment_post_status"):
            lt.sql("CREATE INDEX idx_community_comment_post_status ON community_comment (post_id, status)")
        if not has_index("idx_community_comment_post_parent"):
            lt.sql("CREATE INDEX idx_community_comment_post_parent ON community_comment (post_id, parent_id)")
        # 직접 만든 FK 인덱스는 MySQL이 지우지 않으므로 V58 상태로 돌리려면 지운다.
        if has_index("fk_community_comment_post"):
            lt.sql("DROP INDEX fk_community_comment_post ON community_comment")
    lt.sql("ANALYZE TABLE community_comment")
    return lt.sql("SELECT GROUP_CONCAT(DISTINCT index_name ORDER BY index_name) FROM information_schema.statistics WHERE table_schema = DATABASE() AND table_name = 'community_comment'")


def cpu_usec(container):
    out = lt.sh("docker", "exec", container, "cat", "/sys/fs/cgroup/cpu.stat").stdout
    return int(next(l.split()[1] for l in out.splitlines() if l.startswith("usage_usec")))


def digests():
    rows = lt.sql("SELECT DIGEST, COUNT_STAR, SUM_ROWS_EXAMINED, SUM_CPU_TIME, REPLACE(LEFT(DIGEST_TEXT, 90), '\\n', ' ') "
                  "FROM performance_schema.events_statements_summary_by_digest WHERE SCHEMA_NAME = DATABASE() AND DIGEST IS NOT NULL")
    return {p[0]: (int(p[1]), int(p[2]), int(p[3]), p[4]) for p in (l.split("\t") for l in rows.splitlines())}


def k6_once(out, vus):
    out.mkdir(parents=True, exist_ok=True); out.chmod(0o777)
    a0, m0, t0 = cpu_usec(lt.APP), cpu_usec(lt.MYSQL), time.time()
    sp.run(lt.k6(out, "/r/k/get-anon.js", {"GET_PATH": PATH, "VUS": vus, "DURATION": "2m"},
                 extra=["--summary-trend-stats", "avg,med,p(95),p(99),max", "--summary-export=/out/k6-summary.json"]),
           stdout=open(out / "k6.log", "w"), stderr=sp.STDOUT, check=True)
    d = time.time() - t0
    m = json.loads((out / "k6-summary.json").read_text())["metrics"]
    t = m["http_req_duration{name:target}"]
    return {"requests": m["http_reqs"]["count"], "rps": round(m["http_reqs"]["count"] / d, 1), "med": t["med"], "p95": t["p(95)"], "p99": t["p(99)"], "max": t["max"],
            "failed": m["http_req_failed"]["passes"], "app_cores": round((cpu_usec(lt.APP) - a0) / 1e6 / d, 3), "mysql_cores": round((cpu_usec(lt.MYSQL) - m0) / 1e6 / d, 3)}


def main():
    lt.require_lock()
    base = lt.run_dir(f"ts046-{SIDE}{os.environ.get('LT_SUFFIX', '')}")
    todo = [v for v in VUS if not (base / f"vu{v}" / "summary.json").exists()]
    if not todo:
        print("skip", SIDE); return
    meta = lt.restart_app(TAG, True)
    meta["indexes"] = set_indexes()
    meta["data"] = lt.sql("SELECT (SELECT COUNT(*) FROM community_post), (SELECT SUM(status = 'ACTIVE') FROM community_post), (SELECT COUNT(*) FROM community_comment)")
    lt.sql("UPDATE performance_schema.setup_consumers SET ENABLED = 'YES' WHERE NAME = 'events_statements_cpu'")
    (base / "meta.json").write_text(json.dumps(meta))
    print(SIDE, TAG, meta["indexes"], meta["data"], flush=True)
    for vus in todo:
        out = base / f"vu{vus}"
        warm = k6_once(out / "warmup", vus); time.sleep(15)
        before = digests()
        runs = []
        for n in (1, 2, 3):
            runs.append(k6_once(out / f"run{n}", vus)); time.sleep(15)
        after = digests()
        reqs = sum(r["requests"] for r in runs)
        stmts = []
        for k, (c, ex, cpu, text) in after.items():
            c0, ex0, cpu0, _ = before.get(k, (0, 0, 0, ""))
            if c > c0:
                stmts.append({"cpu_ms_per_req": (cpu - cpu0) / 1e9 / reqs, "calls_per_req": (c - c0) / reqs, "rows_per_call": (ex - ex0) / (c - c0), "text": text})
        stmts.sort(key=lambda s: -s["cpu_ms_per_req"])
        total = sum(s["cpu_ms_per_req"] for s in stmts)
        for s in stmts:
            s["share"] = s["cpu_ms_per_req"] / total if total else 0
        summary = {"side": SIDE, "tag": TAG, "vus": vus, "warmup": warm, "runs": runs, "stmt_cpu_ms_per_req": total, "top": stmts[:5]}
        (out / "summary.json").write_text(json.dumps(summary, ensure_ascii=False, indent=1))
        print(f"{SIDE} vu{vus} p95 " + " / ".join(f"{r['p95']:.1f}" for r in runs) + " ms, rps " + " / ".join(str(r["rps"]) for r in runs)
              + ", mysql " + " / ".join(str(r["mysql_cores"]) for r in runs) + f", stmt cpu/req {total:.2f}ms, fail {sum(r['failed'] for r in runs)}", flush=True)


if __name__ == "__main__":
    main()
