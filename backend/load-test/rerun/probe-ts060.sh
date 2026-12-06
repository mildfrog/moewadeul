#!/usr/bin/env bash
# 사용: LT_GROUP=<결과 폴더> withlock.sh ./probe-ts060.sh [회수]. TS-060 조건으로 돌리는 동안 k6 자리(CPU 4-7), 앱 자리(CPU 0,1), 맥 호스트에서 probe.py를 함께 돌린다.
# 부하 중 모든 요청이 잠깐 멈춘 순간이 어디서 났는지 가르려는 측정이다. 결과는 runs/ts060-probe-<n>/, 탐침은 run.py가 결과 폴더를 지우므로 probe/ts060-probe-<n>/에 쓴다.
set -euo pipefail
cd "$(dirname "$0")"
N=${1:-4}; NEW=${NEW:-rerun-b108961f}; OLD060=32e70239
MIX="script=mix tomcat=70 stub=1700,1700,1700,7000,1700 k6_VUS=50 k6_DURATION=3m k6_WEATHER_RATE=50 k6_HOT_RATE=8 k6_AI_RATE=3 k6_ATTACH_VUS=12"
. ./env.sh
RES=$(python3 -c "import lt; print(lt.RESULTS)")
for n in $(seq 1 "$N"); do
  name=ts060-probe-$n; out=$RES/probe/$name
  [ -f "$RES/runs/$name/result.json" ] && { echo "skip $name"; continue; }
  mkdir -p "$out"; chmod 777 "$out"
  docker run -d --rm --name lt-probe-k6 --cpuset-cpus 4-7 -v "$PWD/probe.py:/p.py:ro" -v "$out:/o" python:3.12-alpine python /p.py 330 /o/probe-k6side.json >/dev/null
  docker run -d --rm --name lt-probe-app --cpuset-cpus 0,1 -v "$PWD/probe.py:/p.py:ro" -v "$out:/o" python:3.12-alpine python /p.py 330 /o/probe-appside.json >/dev/null
  python3 probe.py 330 "$out/probe-host.json" &
  if (( n % 2 )); then LT_OLD_SHA=$OLD060 python3 run.py rerun-$OLD060 "$name" $MIX; else python3 run.py "$NEW" "$name" $MIX k6_CONFIRM=1; fi
  wait
  until [ -f "$out/probe-k6side.json" ] && [ -f "$out/probe-appside.json" ]; do sleep 2; done
done
echo "probe-ts060 done $(date +%T)"
