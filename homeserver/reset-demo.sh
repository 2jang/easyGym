#!/usr/bin/env bash
# 데모 데이터를 처음 상태로 되돌린다. 홈서버에서 매일 한 번 자동으로 실행된다(~/Servers/_infra/bin/reset-demo.sh).
#
# 데모 계정이 로그인 화면에 공개돼 있어서 방문자가 글을 지우거나 비밀번호를 바꿀 수 있다.
# 방문자가 가입하면서 넣은 정보도 하루 안에 지워진다.
#   1. 데모 덤프(../_infra/dumps/easygymdb.demo.sql, 개인정보를 가짜 값으로 바꾼 것)를 다시 넣는다.
#   2. 데모 계정을 다시 맞춘다(make-demo-accounts.sh).
set -euo pipefail
cd "$(dirname "$(readlink -f "$0")")/.."
db=../_infra/secrets/db-easygymdb.env
dump=../_infra/dumps/easygymdb.demo.sql
[ -f "$dump" ] || { echo "$dump 이(가) 없어 되돌리지 않습니다." >&2; exit 1; }
set -a; . "$db"; set +a
docker exec -i -e MYSQL_PWD="$DB_PASSWORD" servers-mysql \
  mysql --default-character-set=utf8mb4 -u"$DB_USER" "$DB_NAME" < "$dump"
homeserver/make-demo-accounts.sh
echo "easyGym 데모 데이터를 되돌렸습니다."
