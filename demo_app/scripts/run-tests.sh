#!/usr/bin/env bash
# Helper for the Testa runner: runs only the JUnit tests for the given automationKeys.
#
#   scripts/run-tests.sh DEMO-ORD-001
#   scripts/run-tests.sh DEMO-LIFE-001 DEMO-LIFE-002
#
# Results:
#   target/testa-results/results.json   (Testa result contract)
#   target/surefire-reports/TEST-*.xml  (standard JUnit XML)
#
# Exit codes: 0 = all tests passed, 1 = failed/errored test (or unknown key),
#             2 = invalid usage (bad key format / no key given).
set -euo pipefail

if [[ $# -eq 0 ]]; then
  echo "Usage: $0 DEMO-XXX-000 [DEMO-XXX-000 ...]" >&2
  exit 2
fi

# Strict format check so no arbitrary command or tag expression can be injected.
for key in "$@"; do
  if [[ ! "$key" =~ ^DEMO-[A-Z]+-[0-9]{3}$ ]]; then
    echo "Invalid automationKey format: '$key' (expected: DEMO-<AREA>-<3 digits>)" >&2
    exit 2
  fi
done

cd "$(dirname "$0")/.."

groups=$(IFS='|'; echo "$*")
keys=$(IFS=','; echo "$*")

rm -rf target/surefire-reports target/testa-results

set +e
./mvnw -B -ntp test \
  -Dgroups="$groups" \
  -Dtesta.keys="$keys" \
  -Dsurefire.failIfNoSpecifiedTests=false
mvn_status=$?
set -e

results=target/testa-results/results.json
if [[ -f "$results" ]] && grep -q '"status" : "ERROR"' "$results"; then
  [[ $mvn_status -eq 0 ]] && mvn_status=1
fi
exit $mvn_status
