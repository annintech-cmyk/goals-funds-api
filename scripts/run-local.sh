#!/usr/bin/env bash
# Start / stop the API on this machine WITHOUT PostgreSQL or Docker, using the in-memory
# H2 database in PostgreSQL mode. Data is lost when it stops.
#   ./scripts/run-local.sh start     build, start on :8080 in the background, wait for health
#   ./scripts/run-local.sh stop
#   ./scripts/run-local.sh restart
#   ./scripts/run-local.sh status
# Log: target/app.log
set -euo pipefail
cd "$(dirname "$0")/.."
PORT="${SERVER_PORT:-8080}"
LOG=target/app.log

stop() {
  pids=$(lsof -ti tcp:"$PORT" || true)
  if [ -n "$pids" ]; then kill $pids; echo "Stopped app on :$PORT"; sleep 2; else echo "Nothing running on :$PORT"; fi
}

start() {
  if curl -sf "localhost:$PORT/actuator/health" >/dev/null; then echo "Already running on :$PORT"; return; fi
  ./scripts/mvn.sh -q -DskipTests compile
  # test scope so the H2 driver (a test dependency) is on the classpath
  ./scripts/mvn.sh -q dependency:build-classpath -Dmdep.includeScope=test -Dmdep.outputFile=target/cp.txt
  DB_URL='jdbc:h2:mem:goalsdb;MODE=PostgreSQL;DB_CLOSE_DELAY=-1' DB_USERNAME=sa DB_PASSWORD= \
    nohup java -cp "target/classes:$(cat target/cp.txt)" com.annintech.goalsfunds.GoalsFundsApplication \
    > "$LOG" 2>&1 &
  for _ in $(seq 1 60); do
    if curl -sf "localhost:$PORT/actuator/health" >/dev/null; then echo "Running on http://localhost:$PORT (log: $LOG)"; return; fi
    sleep 1
  done
  echo "App did not start, last log lines:" >&2; tail -30 "$LOG" >&2; exit 1
}

case "${1:-start}" in
  start) start ;;
  stop) stop ;;
  restart) stop; start ;;
  status) curl -sf "localhost:$PORT/actuator/health" && echo || echo "Not running on :$PORT" ;;
  *) echo "usage: $0 start|stop|restart|status" >&2; exit 2 ;;
esac
