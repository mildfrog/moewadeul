#!/usr/bin/env bash
# 사용: withspin.sh <명령...>. 남는 vCPU(기본 8,9, LT_SPIN_CPUS)를 계속 돌리는 컨테이너를 켠 채 명령을 돌리고 끈다.
# 앱·MySQL이 CPU를 조금만 쓰는 측정에서 맥이 VM CPU를 느리게 돌려 같은 요청의 CPU 시간이 2배 넘게 늘었다(12-06 #1203). 날마다 다른 이 상태를 없애려고 쓴다.
CPUS=${LT_SPIN_CPUS:-8 9}
off() { for c in $CPUS; do docker rm -f lt-spin-$c >/dev/null 2>&1; done; }
trap off EXIT
for c in $CPUS; do docker run -d --rm --name lt-spin-$c --cpuset-cpus=$c python:3.12-alpine python -c "while True: pass" >/dev/null; done
"$@"
