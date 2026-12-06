#!/usr/bin/env bash
# 사용: LT_GROUP=<결과 폴더> withlock.sh ./batch1203.sh [ts029 ts060 ts046]. #1203 재측정. 결과가 있는 실행은 건너뛰므로 끊긴 뒤 같은 명령으로 이어서 돈다.
# 이미지: NEW는 신고 줄 서기(#1204)와 업로드 확인(#1205) 뒤 develop, 029는 #1204 직전, 060은 #1205 직전, 046은 TS-046을 고치기 전 커밋이다.
set -euo pipefail
cd "$(dirname "$0")"
NEW=${NEW:-rerun-b108961f}; OLD029=a4996ea5; OLD060=32e70239; OLD046=2532b51
PARTS=${*:-ts029 ts060 ts046}
has() { [[ " $PARTS " == *" $1 "* ]]; }

if has ts029; then
  # 표제 조건(풀 10, 신고 20, 박지 행 60초 잠금, 디스크 제한). 전후를 번갈아 3회.
  for n in 1 2 3; do
    LT_OLD_SHA=$OLD029 python3 case2.py rerun-$OLD029 ts029-before-$n 10 20 60 1
    python3 case2.py "$NEW" ts029-after-$n 10 20 60 1
  done
  # 잠금 대기 한도 3초와 10초. 같은 60초 잠금과, 한도 사이에 끝나는 4초 잠금에서 1회씩(5초는 4초 잠금만 더 잰다).
  for w in 3 10; do LOCK_WAIT=$w python3 case2.py "$NEW" ts029-wait$w-hold60 10 20 60 1; done
  for w in 3 5 10; do LOCK_WAIT=$w python3 case2.py "$NEW" ts029-wait$w-hold4 10 20 4 1; done
fi

if has ts060; then
  # 넷 다 느림(기상청·천문연·S3 HEAD 1.7초, OpenAI 7초), 날씨 초당 50건+찬 격자 8건, AI 3건, 첨부 12 VU, 지도 50 VU 3분, Tomcat 70. 전후를 번갈아 3회.
  SLOW=1700,1700,1700,7000,1700
  MIX="script=mix tomcat=70 stub=$SLOW k6_VUS=50 k6_DURATION=3m k6_WEATHER_RATE=50 k6_HOT_RATE=8 k6_AI_RATE=3 k6_ATTACH_VUS=12"
  for n in 1 2 3; do
    LT_OLD_SHA=$OLD060 python3 run.py rerun-$OLD060 ts060-before-$n $MIX
    python3 run.py "$NEW" ts060-after-$n $MIX k6_CONFIRM=1
  done
fi

if has ts046; then
  # 공개 글 목록. 후 → 전 순서로 VU 50·100·200·300, VU마다 워밍업 1회 뒤 3회.
  python3 ts046.py "$NEW" after 50 100 200 300
  LT_OLD_SHA=$OLD046 python3 ts046.py rerun-$OLD046 before 50 100 200 300
fi
echo "batch1203 done $(date +%T)"
