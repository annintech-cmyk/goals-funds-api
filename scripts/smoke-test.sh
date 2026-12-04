#!/usr/bin/env sh
# End-to-end smoke test against a running API (used by the CI pipeline on the
# freshly built Docker image, and handy locally):
#   ./scripts/smoke-test.sh http://localhost:8080
# Exits non-zero on the first failed check.
set -eu
BASE="${1:-http://localhost:8080}"
JSON='Content-Type: application/json'
USER_BODY='{"email":"smoke@example.com","name":"Smoke"}'

check() {  # check <name> <expected-status> <curl args...>
  name="$1"; expected="$2"; shift 2
  status=$(curl -s -o /tmp/smoke-body -w '%{http_code}' "$@")
  if [ "$status" = "$expected" ]; then
    echo "PASS  $name ($status)"
  else
    echo "FAIL  $name: expected $expected, got $status"; cat /tmp/smoke-body; echo; exit 1
  fi
}

echo "Waiting for $BASE/actuator/health ..."
i=0
until curl -sf "$BASE/actuator/health" >/dev/null; do
  i=$((i+1)); [ "$i" -ge 60 ] && { echo "App did not become healthy"; exit 1; }; sleep 2
done

check "health is public"            200 "$BASE/actuator/health"
check "goals need a token"          401 "$BASE/api/goals"
check "register"                    201 -X POST "$BASE/api/auth/register" -H "$JSON" -d "$USER_BODY"
check "login"                       200 -X POST "$BASE/api/auth/login"    -H "$JSON" -d "$USER_BODY"
TOKEN=$(sed -n 's/.*"token":"\([^"]*\)".*/\1/p' /tmp/smoke-body)
[ -n "$TOKEN" ] || { echo "FAIL  login returned no token"; exit 1; }
AUTH="Authorization: Bearer $TOKEN"

check "create goal"                 201 -X POST "$BASE/api/goals" -H "$AUTH" -H "$JSON" -d '{"goalName":"Smoke goal","goalAmount":100}'
GOAL_ID=$(sed -n 's/.*"id":\([0-9]*\).*/\1/p' /tmp/smoke-body)
check "list goals"                  200 "$BASE/api/goals" -H "$AUTH"
check "update goal"                 200 -X PUT "$BASE/api/goals/$GOAL_ID" -H "$AUTH" -H "$JSON" -d '{"goalName":"Smoke goal","goalAmount":200}'
check "create fund"                 201 -X POST "$BASE/api/funds" -H "$AUTH" -H "$JSON" -d '{"fundGoalName":"Smoke goal","fundAmount":50}'
check "delete goal"                 204 -X DELETE "$BASE/api/goals/$GOAL_ID" -H "$AUTH"
check "deleted goal is gone"        404 "$BASE/api/goals/$GOAL_ID" -H "$AUTH"
check "fake token is rejected"      401 "$BASE/api/goals" -H "Authorization: Bearer not.a.token"
# AI checks that work without Ollama: the MCP server answers tools/list, and both AI endpoints need a token.
check "mcp needs a token"           401 -X POST "$BASE/mcp" -H "$JSON" -d '{}'
check "ai ask needs a token"        401 -X POST "$BASE/api/ai/ask" -H "$JSON" -d '{"question":"hi"}'
check "mcp lists tools"             200 -X POST "$BASE/mcp" -H "$AUTH" -H "$JSON" -H 'Accept: application/json, text/event-stream' \
      -d '{"jsonrpc":"2.0","id":1,"method":"tools/list","params":{}}'
grep -q getHighestGoal /tmp/smoke-body || { echo "FAIL  tools/list has no getHighestGoal"; exit 1; }
echo "All smoke tests passed"
