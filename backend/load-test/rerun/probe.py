#!/usr/bin/env python3
"""1ms마다 깨어나 늦게 깬 시각을 적는다. 사용: probe.py <초> <출력 파일>.

부하 중 모든 요청이 잠깐 멈춘 순간이 k6 자리, 앱 자리, 맥 호스트 가운데 어디서 났는지 가르려고, 세 곳에서 동시에 돌려 끊긴 시각을 맞춰 본다.
20ms 넘게 늦게 깬 경우만 (깨어난 벽시계 시각, 늦은 ms)로 남긴다.
"""
import json, sys, time

dur, out = float(sys.argv[1]), sys.argv[2]
end = time.time() + dur
late = []
n = 0
prev = time.monotonic()
while time.time() < end:
    time.sleep(0.001)
    now = time.monotonic()
    n += 1
    gap = (now - prev) * 1000
    if gap > 20:
        late.append((round(time.time(), 3), round(gap, 1)))
    prev = now
json.dump({"ticks": n, "late": late}, open(out, "w"))
