#!/usr/bin/env bash
# 공용 개발 DB(OCI VM) 터널을 관리하고 dev 프로파일로 앱을 띄운다.
#
#   ./scripts/dev.sh           터널 확인/연결 후 앱 실행
#   ./scripts/dev.sh up        터널만 연결
#   ./scripts/dev.sh down      터널 끊기
#   ./scripts/dev.sh status    상태 확인
#   ./scripts/dev.sh db        mysql 클라이언트로 접속
#
# 경로나 포트를 바꾸려면 환경변수로 덮어쓴다.
#   RECARE_SSH_KEY / RECARE_VM_HOST / RECARE_DB_PORT
set -euo pipefail

VM_HOST="${RECARE_VM_HOST:-ubuntu@158.179.163.113}"
SSH_KEY="${RECARE_SSH_KEY:-$HOME/Desktop/Hwang/ssh keys/ssh-key-2026-07-07.key}"
LOCAL_PORT="${RECARE_DB_PORT:-3308}"
REMOTE_PORT=3307
FWD="${LOCAL_PORT}:127.0.0.1:${REMOTE_PORT}"

ssh_opts=(-i "$SSH_KEY"
          -o ExitOnForwardFailure=yes
          -o ServerAliveInterval=30
          -o ServerAliveCountMax=3
          -o StrictHostKeyChecking=accept-new)

is_up() { nc -z 127.0.0.1 "$LOCAL_PORT" >/dev/null 2>&1; }

need_key() {
  [ -f "$SSH_KEY" ] || { echo "SSH 키를 찾을 수 없습니다: $SSH_KEY" >&2
                         echo "RECARE_SSH_KEY 환경변수로 경로를 지정하세요." >&2; exit 1; }
}

up() {
  if is_up; then echo "터널 이미 연결돼 있음 (localhost:${LOCAL_PORT})"; return 0; fi
  need_key
  echo "터널 연결 중... (localhost:${LOCAL_PORT} -> VM 127.0.0.1:${REMOTE_PORT})"
  ssh "${ssh_opts[@]}" -f -N -L "$FWD" "$VM_HOST"
  for _ in $(seq 1 30); do
    is_up && { echo "연결됨"; return 0; }
    sleep 1
  done
  echo "터널 연결 실패" >&2; return 1
}

down() {
  if pkill -f "ssh.*-L ${FWD}" 2>/dev/null; then echo "터널 끊음"; else echo "떠 있는 터널 없음"; fi
}

status() {
  if is_up; then
    echo "터널: 연결됨 (localhost:${LOCAL_PORT})"
    pgrep -f "ssh.*-L ${FWD}" | sed 's/^/  pid /'
  else
    echo "터널: 끊김"
  fi
}

db_password() {
  need_key
  ssh "${ssh_opts[@]}" "$VM_HOST" 'grep ^MYSQL_PASSWORD ~/recare/.env | cut -d= -f2'
}

case "${1:-run}" in
  up)     up ;;
  down)   down ;;
  status) status ;;
  db)
    up
    MYSQL_PWD="$(db_password)" exec mysql -h 127.0.0.1 -P "$LOCAL_PORT" -urecare recare
    ;;
  run)
    up
    export DB_PASSWORD="$(db_password)"
    echo "dev 프로파일로 실행합니다."
    SPRING_PROFILES_ACTIVE=dev exec ./gradlew bootRun
    ;;
  *)
    sed -n '2,15p' "$0" | sed 's/^# \{0,1\}//'
    exit 1
    ;;
esac
