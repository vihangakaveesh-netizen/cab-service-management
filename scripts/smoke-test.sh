#!/usr/bin/env sh
# Smoke test for the Cab Service backend.
# Usage: BASE_URL=https://your-app.onrender.com ./scripts/smoke-test.sh
# If the WAR is deployed under a context path, include it in BASE_URL.
set -eu

BASE_URL="${BASE_URL:-http://localhost:8080}"
BASE_URL="${BASE_URL%/}"
FAILED=0

check() {
  name="$1"
  url="$2"
  expected="$3"
  tmp="$(mktemp)"
  code="$(curl -sS -m 30 -o "$tmp" -w '%{http_code}' "$url" || echo 000)"
  if [ "$code" = "200" ] && grep -q "$expected" "$tmp"; then
    echo "PASS  $name"
  else
    echo "FAIL  $name (HTTP $code, expected body to contain: $expected)"
    FAILED=1
  fi
  rm -f "$tmp"
}

echo "Smoke testing $BASE_URL"
check "GET /health" "$BASE_URL/health" '"status":"ok"'
check "GET /api/v1/fare" "$BASE_URL/api/v1/fare?vehicleType=Car&distanceKm=12.5&peak=false" '"totalFareLkr":1687.50'
check "GET /soap/fare?wsdl" "$BASE_URL/soap/fare?wsdl" 'CabFareService'

if [ "$FAILED" -ne 0 ]; then
  echo "Smoke test FAILED"
  exit 1
fi
echo "Smoke test passed"
