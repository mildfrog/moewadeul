#!/usr/bin/env bash
# 사용: withspin.sh <명령...>. 남는 vCPU(기본 8,9, LT_SPIN_CPUS)를 계속 돌리는 컨테이너를 켠 채 명령을 돌리고 끈다.
# 이 맥의 VM은 바쁜 vCPU 수에 따라 한 vCPU의 속도가 바뀐다(12-06 #1203). 가벼운 부하(TS-060)는 2개를 돌리면 같은 요청의 CPU 시간이 절반 아래로 줄고, 4개를 돌리면 다시 늘었다. 전후 비교는 같은 설정으로 번갈아 잴 때만 쓴다.
CPUS=${LT_SPIN_CPUS:-8 9}
off() { for c in $CPUS; do docker rm -f lt-spin-$c >/dev/null 2>&1; done; }
trap off EXIT
for c in $CPUS; do docker run -d --rm --name lt-spin-$c --cpuset-cpus=$c python:3.12-alpine python -c "while True: pass" >/dev/null; done
"$@"
