#!/usr/bin/env bash
# 홈서버의 DB 에 데모 계정 세 개(일반 회원, 사업자, 관리자)를 만든다. 여러 번 실행해도 된다.
#
# - 비밀번호는 처음 실행할 때 무작위로 만들어 ../_infra/secrets/demo-easygym.txt(권한 600)에 적는다.
#   다시 실행하면 그 파일에 적힌 값으로 계정을 다시 맞춘다. 값은 화면에 출력하지 않는다.
# - 데모 데이터를 처음 상태로 되돌릴 때: 덤프(easygymdb.demo.sql)를 다시 넣고 이 스크립트를 실행한다.
# - 이 앱은 비밀번호를 평문으로 저장하고 비교한다. 다른 곳에서 쓰는 비밀번호를 여기에 적지 않는다.
set -euo pipefail
cd "$(dirname "$(readlink -f "$0")")/.."
db=../_infra/secrets/db-easygymdb.env
out=../_infra/secrets/demo-easygym.txt
if [ ! -f "$db" ]; then
  echo "$db 이(가) 없습니다. 먼저 ~/Servers/_infra/bin/provision-db.sh easygymdb 를 실행하세요." >&2
  exit 1
fi
set -a; . "$db"; set +a

# 가입 화면의 규칙(영문, 숫자, 특수문자 포함 8~20자)에 맞는 무작위 비밀번호
new_password() { echo "demo-$(openssl rand -hex 6)$((RANDOM % 10))"; }

if [ ! -f "$out" ]; then
  umask 077
  {
    echo "# easyGym 데모 계정. 비밀번호는 서버에서 무작위로 만든 값이다."
    echo "# 로그인 화면 - 일반 회원: /member/loginForm  사업자: /member/operLoginForm  관리자: /admin/loginForm"
    echo "MEMBER_ID=demouser01"
    echo "MEMBER_PASSWORD=$(new_password)"
    echo "OPERATOR_ID=demooper01"
    echo "OPERATOR_PASSWORD=$(new_password)"
    echo "ADMIN_ID=demoadmin01"
    echo "ADMIN_PASSWORD=$(new_password)"
  } > "$out"
  echo "$out 을(를) 만들었습니다."
fi
set -a; . "$out"; set +a

docker exec -i -e MYSQL_PWD="$DB_PASSWORD" servers-mysql \
  mysql --default-character-set=utf8mb4 -u"$DB_USER" "$DB_NAME" <<SQL
INSERT INTO member_tbl
  (memberName, memberId, memberPwd, memberPhone, memberEmail, memberAddr, memberPost,
   memberCreatedAt, memberState, memberGender, memberMarketing, memberPoints)
VALUES
  ('데모회원', '$MEMBER_ID', '$MEMBER_PASSWORD', '010-0000-0000', 'demo-member@example.com',
   '서울특별시 데모구 데모로 1', '00000', CURDATE(), 1, '1', NULL, 0)
ON DUPLICATE KEY UPDATE memberPwd = '$MEMBER_PASSWORD', memberState = 1;

INSERT INTO operators_tbl
  (operatorName, operatorId, operatorPwd, operatorPhone, operatorEmail, operatorResNo,
   operatorImgName, operatorCreatedAt, operatorState)
VALUES
  ('데모사업자', '$OPERATOR_ID', '$OPERATOR_PASSWORD', '010-0000-0000', 'demo-operator@example.com', 0,
   '', CURDATE(), 1)
ON DUPLICATE KEY UPDATE operatorPwd = '$OPERATOR_PASSWORD', operatorState = 1;

INSERT INTO admin_tbl (adminId, adminPwd, adminPhone, adminEmail)
SELECT '$ADMIN_ID', '$ADMIN_PASSWORD', '010-0000-0000', 'demo-admin@example.com' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM admin_tbl WHERE adminId = '$ADMIN_ID');
UPDATE admin_tbl SET adminPwd = '$ADMIN_PASSWORD' WHERE adminId = '$ADMIN_ID';
SQL
echo "데모 계정을 맞췄습니다: 일반 회원 $MEMBER_ID, 사업자 $OPERATOR_ID, 관리자 $ADMIN_ID (비밀번호는 $out)"
