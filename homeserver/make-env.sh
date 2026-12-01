#!/usr/bin/env bash
# 홈서버에서 한 번 실행해 .env.homeserver 를 만든다.
# 이미 있으면 그대로 둔다. 값은 화면에 출력하지 않는다.
#
# 먼저 DB 가 있어야 한다: ~/Servers/_infra/bin/provision-db.sh easygymdb
set -euo pipefail
cd "$(dirname "$(readlink -f "$0")")/.."
f=.env.homeserver
if [ -f "$f" ]; then
  echo "$f 이(가) 이미 있어 그대로 둡니다."
  exit 0
fi
db=../_infra/secrets/db-easygymdb.env
if [ ! -f "$db" ]; then
  echo "$db 이(가) 없습니다. 먼저 ~/Servers/_infra/bin/provision-db.sh easygymdb 를 실행하세요." >&2
  exit 1
fi
set -a; . "$db"; set +a
umask 077
{
  echo "# 홈서버 전용 설정. 저장소에 올리지 않는다."
  echo "# DB 접속 정보 (공용 MySQL 의 easygymdb)"
  echo "SPRING_DATASOURCE_URL=jdbc:mysql://${DB_HOST}:${DB_PORT}/${DB_NAME}?allowMultiQueries=true"
  echo "SPRING_DATASOURCE_USERNAME=${DB_USER}"
  echo "SPRING_DATASOURCE_PASSWORD=${DB_PASSWORD}"
  echo "# Cloudflare Turnstile(봇 방지). 아래 두 값은 Cloudflare 문서에 공개된 시험용 키(항상 통과)다."
  echo "# 실제 위젯을 쓰려면 easygym.2jang.dev 용 위젯을 만들어 두 값을 바꾸고 서비스를 다시 시작한다."
  echo "TURNSTILE_SITEKEY=1x00000000000000000000AA"
  echo "TURNSTILE_SECRET=1x0000000000000000000000000000000AA"
} > "$f"
echo "$f 을(를) 만들었습니다. 항목: $(grep -oE '^[A-Z_0-9]+' "$f" | tr '\n' ' ')"
