#!/usr/bin/env bash
# 사용: withlock.sh seed/seed.sh <APP_TAG>. 측정 볼륨(${LT_PROJECT}_mysql-data)을 새로 만든다. 볼륨이 이미 있으면 멈춘다.
# 앱을 한 번 띄워 Flyway로 스키마를 만든 뒤 앱을 세우고, 첫 단계 시드(장소 100만, 회원 2,001명)와 TS-046 글·댓글(community.sql)을 넣는다.
set -euo pipefail
. "$(dirname "$0")/../env.sh"
TAG=${1:?APP_TAG}
VOL=${LT_PROJECT}_mysql-data
! docker volume inspect "$VOL" >/dev/null 2>&1 || { echo "$VOL 볼륨이 이미 있다" >&2; exit 1; }
export APP_TAG=$TAG LT_DISK=0
"$S/lt.sh" up -d mysql caddy extstub smtpsink app
for i in $(seq 1 300); do
  [ "$(curl -s -m 2 http://127.0.0.1:8081/actuator/health | grep -c '"UP"')" = 1 ] && break; sleep 2
done
"$S/lt.sh" stop app
echo "$(date +%T) schema ready"
COMPOSE_PROJECT_NAME=$LT_PROJECT COMPOSE_PROJECT_DIRECTORY=$LT_DIR LT_TOOLS=$S APP_IMAGE=moewadeul-lt-app:$TAG \
  COMPOSE_FILE="$ROOT/deploy/docker-compose.prod.yml:$S/override.yml" ENV_FILE="$LT_DIR/opt.env" SEED_STAGES=base \
  "$ROOT/backend/load-test/seed/seed.sh"
PW=$(grep ^DB_ROOT_PASSWORD= "$LT_DIR/opt.env" | cut -d= -f2 | tr -d "'\"")
DB=$(grep ^DB_NAME= "$LT_DIR/opt.env" | cut -d= -f2 | tr -d "'\"")
q() { docker exec -i -e MYSQL_PWD="$PW" "$LT_PROJECT-mysql-1" mysql -uroot --default-character-set=utf8mb4 "$DB" "$@"; }
[ "$(q -N -e 'SELECT COUNT(*) FROM community_post')" = 0 ] || { echo "community_post가 비어 있지 않다" >&2; exit 1; }
q < "$S/seed/community.sql"
echo "$(date +%T) seed done"
