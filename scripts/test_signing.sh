#!/bin/bash
# test_signing.sh - Complete Signing Protocol Test Script
# Usage: ./test_signing.sh [base_url]
# Example: ./test_signing.sh http://192.168.100.173:8080

set -e

# Configuration
BASE_URL="${1:-http://192.168.100.173:8080}"
MESSAGE="0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef"

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

echo "=============================================="
echo "  TSS Signing Protocol - Test Suite"
echo "=============================================="
echo "Base URL: $BASE_URL"
echo "Started at: $(date)"
echo ""

# Function to print test result
print_result() {
    if [ $1 -eq 0 ]; then
        echo -e "${GREEN}[PASS]${NC} $2"
    else
        echo -e "${RED}[FAIL]${NC} $2"
    fi
}

# Test counter
PASS=0
FAIL=0

# ============================================
# TEST 1: Health Check
# ============================================
echo -e "\n${YELLOW}[TEST 1] Health Check${NC}"
HEALTH=$(curl -s $BASE_URL/health)
if echo $HEALTH | grep -q '"status":"ok"'; then
    print_result 0 "Backend is healthy"
    ((PASS++))
else
    print_result 1 "Backend health check failed"
    ((FAIL++))
    echo "Response: $HEALTH"
fi

# ============================================
# TEST 2: KeyGen (if needed)
# ============================================
echo -e "\n${YELLOW}[TEST 2] KeyGen Session${NC}"
echo "Starting KeyGen... (this takes 2-3 minutes)"

KEYGEN=$(curl -s -X POST $BASE_URL/keygen/start \
  -H "Content-Type: application/json" \
  -d '{"threshold": 2, "parties": 3, "partyIds": ["device1", "device2", "device3"]}')

SESSION_ID=$(echo $KEYGEN | jq -r '.sessionId // empty')
STATUS=$(echo $KEYGEN | jq -r '.status // empty')

if [ -n "$SESSION_ID" ] && [ "$STATUS" = "completed" ]; then
    print_result 0 "KeyGen completed: $SESSION_ID"
    ((PASS++))
else
    print_result 1 "KeyGen failed"
    ((FAIL++))
    echo "Response: $KEYGEN"
    exit 1
fi

# ============================================
# TEST 3: Start Signing - Happy Path
# ============================================
echo -e "\n${YELLOW}[TEST 3] Start Signing - Happy Path${NC}"
echo "Starting signing... (this takes 30-60 seconds)"

START_TIME=$(date +%s)
SIGNING=$(curl -s -X POST $BASE_URL/signing/start \
  -H "Content-Type: application/json" \
  -d "{\"keygenSessionId\": \"$SESSION_ID\", \"message\": \"$MESSAGE\", \"signerIds\": [\"device1\", \"device2\"]}")
END_TIME=$(date +%s)
DURATION=$((END_TIME - START_TIME))

SIGNING_ID=$(echo $SIGNING | jq -r '.signingId // empty')
SIGNING_STATUS=$(echo $SIGNING | jq -r '.status // empty')

if [ -n "$SIGNING_ID" ] && [ "$SIGNING_STATUS" = "completed" ]; then
    print_result 0 "Signing completed in ${DURATION}s: $SIGNING_ID"
    ((PASS++))
else
    print_result 1 "Signing failed"
    ((FAIL++))
    echo "Response: $SIGNING"
fi

# ============================================
# TEST 4: Get Signature
# ============================================
echo -e "\n${YELLOW}[TEST 4] Get Signature${NC}"

SIG_RESPONSE=$(curl -s $BASE_URL/signing/$SIGNING_ID/signature)
R=$(echo $SIG_RESPONSE | jq -r '.r // empty')
S=$(echo $SIG_RESPONSE | jq -r '.s // empty')
V=$(echo $SIG_RESPONSE | jq -r '.v // empty')
SIGNATURE=$(echo $SIG_RESPONSE | jq -r '.signature // empty')

if [ -n "$R" ] && [ -n "$S" ] && [ -n "$V" ]; then
    print_result 0 "Got signature components (r, s, v=$V)"
    ((PASS++))
    echo "  R: ${R:0:20}..."
    echo "  S: ${S:0:20}..."
    echo "  Signature: ${SIGNATURE:0:40}..."
else
    print_result 1 "Failed to get signature"
    ((FAIL++))
    echo "Response: $SIG_RESPONSE"
fi

# ============================================
# TEST 5: Verify Signature - Valid
# ============================================
echo -e "\n${YELLOW}[TEST 5] Verify Signature - Valid${NC}"

VERIFY=$(curl -s -X POST $BASE_URL/signing/verify \
  -H "Content-Type: application/json" \
  -d "{\"keygenSessionId\": \"$SESSION_ID\", \"message\": \"$MESSAGE\", \"signature\": \"$SIGNATURE\"}")

VALID=$(echo $VERIFY | jq -r '.valid // empty')

if [ "$VALID" = "true" ]; then
    print_result 0 "Signature verified successfully"
    ((PASS++))
else
    print_result 1 "Signature verification failed"
    ((FAIL++))
    echo "Response: $VERIFY"
fi

# ============================================
# TEST 6: Invalid Session ID
# ============================================
echo -e "\n${YELLOW}[TEST 6] Error - Invalid Session ID${NC}"

ERROR_RESP=$(curl -s -X POST $BASE_URL/signing/start \
  -H "Content-Type: application/json" \
  -d '{"keygenSessionId": "invalid_session", "message": "'$MESSAGE'", "signerIds": ["device1", "device2"]}')

if echo $ERROR_RESP | grep -qi "error\|not found"; then
    print_result 0 "Correctly rejected invalid session"
    ((PASS++))
else
    print_result 1 "Should have rejected invalid session"
    ((FAIL++))
    echo "Response: $ERROR_RESP"
fi

# ============================================
# TEST 7: Invalid Message Format
# ============================================
echo -e "\n${YELLOW}[TEST 7] Error - Invalid Message (Not Hex)${NC}"

ERROR_RESP=$(curl -s -X POST $BASE_URL/signing/start \
  -H "Content-Type: application/json" \
  -d "{\"keygenSessionId\": \"$SESSION_ID\", \"message\": \"not_a_hex_string!!\", \"signerIds\": [\"device1\", \"device2\"]}")

if echo $ERROR_RESP | grep -qi "error\|hex"; then
    print_result 0 "Correctly rejected non-hex message"
    ((PASS++))
else
    print_result 1 "Should have rejected non-hex message"
    ((FAIL++))
    echo "Response: $ERROR_RESP"
fi

# ============================================
# TEST 8: Message Too Short
# ============================================
echo -e "\n${YELLOW}[TEST 8] Error - Message Too Short${NC}"

SHORT_MSG="0123456789abcdef"  # Only 8 bytes
ERROR_RESP=$(curl -s -X POST $BASE_URL/signing/start \
  -H "Content-Type: application/json" \
  -d "{\"keygenSessionId\": \"$SESSION_ID\", \"message\": \"$SHORT_MSG\", \"signerIds\": [\"device1\", \"device2\"]}")

if echo $ERROR_RESP | grep -qi "error\|32 bytes\|length"; then
    print_result 0 "Correctly rejected short message"
    ((PASS++))
else
    print_result 1 "Should have rejected short message"
    ((FAIL++))
    echo "Response: $ERROR_RESP"
fi

# ============================================
# TEST 9: Not Enough Signers
# ============================================
echo -e "\n${YELLOW}[TEST 9] Error - Only 1 Signer${NC}"

ERROR_RESP=$(curl -s -X POST $BASE_URL/signing/start \
  -H "Content-Type: application/json" \
  -d "{\"keygenSessionId\": \"$SESSION_ID\", \"message\": \"$MESSAGE\", \"signerIds\": [\"device1\"]}")

if echo $ERROR_RESP | grep -qi "error\|at least 2"; then
    print_result 0 "Correctly rejected single signer"
    ((PASS++))
else
    print_result 1 "Should have rejected single signer"
    ((FAIL++))
    echo "Response: $ERROR_RESP"
fi

# ============================================
# TEST 10: Verify with Wrong Message
# ============================================
echo -e "\n${YELLOW}[TEST 10] Verify - Wrong Message${NC}"

WRONG_MSG="ffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffff"
VERIFY=$(curl -s -X POST $BASE_URL/signing/verify \
  -H "Content-Type: application/json" \
  -d "{\"keygenSessionId\": \"$SESSION_ID\", \"message\": \"$WRONG_MSG\", \"signature\": \"$SIGNATURE\"}")

VALID=$(echo $VERIFY | jq -r '.valid // empty')

if [ "$VALID" = "false" ]; then
    print_result 0 "Correctly rejected wrong message"
    ((PASS++))
else
    print_result 1 "Should have rejected wrong message"
    ((FAIL++))
    echo "Response: $VERIFY"
fi

# ============================================
# TEST 11: Different Signer Combination
# ============================================
echo -e "\n${YELLOW}[TEST 11] Different Signers (device1 + device3)${NC}"
echo "Starting signing with different signers..."

SIGNING2=$(curl -s -X POST $BASE_URL/signing/start \
  -H "Content-Type: application/json" \
  -d "{\"keygenSessionId\": \"$SESSION_ID\", \"message\": \"$MESSAGE\", \"signerIds\": [\"device1\", \"device3\"]}")

SIGNING_ID2=$(echo $SIGNING2 | jq -r '.signingId // empty')
STATUS2=$(echo $SIGNING2 | jq -r '.status // empty')

if [ -n "$SIGNING_ID2" ] && [ "$STATUS2" = "completed" ]; then
    print_result 0 "Signing with device1+device3 succeeded"
    ((PASS++))
else
    print_result 1 "Signing with different combination failed"
    ((FAIL++))
    echo "Response: $SIGNING2"
fi

# ============================================
# SUMMARY
# ============================================
echo ""
echo "=============================================="
echo "  TEST SUMMARY"
echo "=============================================="
echo -e "Passed: ${GREEN}$PASS${NC}"
echo -e "Failed: ${RED}$FAIL${NC}"
echo "Total:  $((PASS + FAIL))"
echo ""
echo "Completed at: $(date)"

if [ $FAIL -eq 0 ]; then
    echo -e "\n${GREEN}All tests passed!${NC}"
    exit 0
else
    echo -e "\n${RED}Some tests failed!${NC}"
    exit 1
fi
