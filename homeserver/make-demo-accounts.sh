#!/usr/bin/env bash
# 홈서버의 DB 에 데모 계정 세 개(일반 회원, 사업자, 관리자)를 만든다. 여러 번 실행해도 된다.
#
# - 계정 정보는 ../_infra/secrets/demo-easygym.txt 에 있다. 없으면 기본값으로 만든다.
#   이 계정은 포트폴리오 데모의 로그인 화면에 미리 넣어 두는 공개 계정이다(DemoLoginConfig).
#   컨테이너가 이 파일을 env_file 로 읽는다(compose.homeserver.yml).
# - 다시 실행하면 그 파일에 적힌 값으로 계정을 다시 맞춘다(방문자가 비밀번호를 바꾸거나 탈퇴해도 되돌아간다).
# - 데모 데이터 전체를 처음 상태로 되돌릴 때는 homeserver/reset-demo.sh 를 쓴다.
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

if [ ! -f "$out" ]; then
  umask 077
  {
    echo "# easyGym 데모 계정. 포트폴리오 데모의 로그인 화면에 미리 넣어 두는 공개 계정이다."
    echo "# 로그인 화면 - 일반 회원: /member/loginForm  사업자: /member/operLoginForm  관리자: /admin/loginForm"
    echo "# 비밀번호는 가입 화면의 규칙(영문, 숫자, 특수문자 포함 8~20자)에 맞춘다."
    echo "DEMO_LOGIN_ENABLED=true"
    echo "DEMO_MEMBER_ID=demouser01"
    echo "DEMO_MEMBER_PASSWORD=demo1234!"
    echo "DEMO_OPERATOR_ID=demooper01"
    echo "DEMO_OPERATOR_PASSWORD=demo1234!"
    echo "DEMO_ADMIN_ID=demoadmin01"
    echo "DEMO_ADMIN_PASSWORD=demo1234!"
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
  ('데모회원', '$DEMO_MEMBER_ID', '$DEMO_MEMBER_PASSWORD', '010-0000-0000', 'demo-member@example.com',
   '서울특별시 데모구 데모로 1', '00000', CURDATE(), 1, '1', NULL, 0)
ON DUPLICATE KEY UPDATE memberPwd = '$DEMO_MEMBER_PASSWORD', memberState = 1;

INSERT INTO operators_tbl
  (operatorName, operatorId, operatorPwd, operatorPhone, operatorEmail, operatorResNo,
   operatorImgName, operatorCreatedAt, operatorState)
VALUES
  ('데모사업자', '$DEMO_OPERATOR_ID', '$DEMO_OPERATOR_PASSWORD', '010-0000-0000', 'demo-operator@example.com', 0,
   '', CURDATE(), 1)
ON DUPLICATE KEY UPDATE operatorPwd = '$DEMO_OPERATOR_PASSWORD', operatorState = 1;

INSERT INTO admin_tbl (adminId, adminPwd, adminPhone, adminEmail)
SELECT '$DEMO_ADMIN_ID', '$DEMO_ADMIN_PASSWORD', '010-0000-0000', 'demo-admin@example.com' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM admin_tbl WHERE adminId = '$DEMO_ADMIN_ID');
UPDATE admin_tbl SET adminPwd = '$DEMO_ADMIN_PASSWORD' WHERE adminId = '$DEMO_ADMIN_ID';
SQL
echo "데모 계정을 맞췄습니다: 일반 회원 $DEMO_MEMBER_ID, 사업자 $DEMO_OPERATOR_ID, 관리자 $DEMO_ADMIN_ID"
