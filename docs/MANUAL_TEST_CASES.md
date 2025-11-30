# Manual Test Cases - Week 2-4 (Signing + Ethereum Integration)

**Version:** 2.0
**Date:** November 30, 2024
**Tester:** ________________
**Device:** ________________
**Backend URL:** http://192.168.100.173:8080
**Sepolia RPC:** https://rpc.sepolia.org
**Explorer:** https://sepolia.etherscan.io

---

## Prerequisites

Trước khi test, cần hoàn thành:

- [ ] Backend đang chạy (`./tss-backend`)
- [ ] Android app đã cài đặt
- [ ] Đã có KeyGen session completed (hoặc tạo mới)
- [ ] **[Ethereum]** Device có kết nối Internet (cho Sepolia RPC)
- [ ] **[Ethereum]** Đã có testnet ETH trong ví (xem Faucet bên dưới)

### Sepolia Faucets (Lấy test ETH)

| Faucet | URL | Yêu cầu |
|--------|-----|---------|
| Alchemy | https://sepoliafaucet.com/ | Alchemy account |
| Infura | https://www.infura.io/faucet/sepolia | Infura account |
| Google Cloud | https://cloud.google.com/application/web3/faucet/ethereum/sepolia | Google account |
| PoW Faucet | https://sepolia-faucet.pk910.de/ | Mining (free) |

---

## Test Environment Setup

### 1. Start Backend

```bash
cd ~/tss-wallet/backend
./tss-backend
# Expected: Server running on :8080
```

### 2. Verify Backend Health

```bash
curl http://192.168.100.173:8080/health
```

**Expected:**
```json
{"service":"tss-wallet-backend","status":"ok","version":"2.0.0-mvp"}
```

---

## Section A: API Tests (cURL/Postman)

### TC-A01: Complete Signing Flow (Happy Path)

| Field | Value |
|-------|-------|
| **ID** | TC-A01 |
| **Title** | Complete Signing Flow - Happy Path |
| **Priority** | 🔴 Critical |
| **Precondition** | Completed KeyGen session |

**Steps:**

1. **Create KeyGen Session (nếu chưa có)**
```bash
curl -X POST http://192.168.100.173:8080/keygen/start \
  -H "Content-Type: application/json" \
  -d '{"threshold": 2, "parties": 3, "partyIds": ["device1", "device2", "device3"]}'
```
- [ ] Response status: 200 OK
- [ ] Response contains `sessionId`
- [ ] Response `status`: "completed"
- [ ] Ghi lại SESSION_ID: ________________

2. **Start Signing**
```bash
SESSION_ID="<your_session_id>"
MESSAGE="0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef"

curl -X POST http://192.168.100.173:8080/signing/start \
  -H "Content-Type: application/json" \
  -d "{\"keygenSessionId\": \"$SESSION_ID\", \"message\": \"$MESSAGE\", \"signerIds\": [\"device1\", \"device2\"]}"
```
- [ ] Response status: 200 OK
- [ ] Response contains `signingId`
- [ ] Response `status`: "completed"
- [ ] Time taken: _______ seconds (expected: 30-60s)
- [ ] Ghi lại SIGNING_ID: ________________

3. **Get Signature**
```bash
SIGNING_ID="<your_signing_id>"

curl http://192.168.100.173:8080/signing/$SIGNING_ID/signature
```
- [ ] Response status: 200 OK
- [ ] Response contains `r` (64 hex chars)
- [ ] Response contains `s` (64 hex chars)
- [ ] Response contains `v` (27 or 28)
- [ ] Response contains `signature` (130 hex chars)
- [ ] Response `status`: "ready"
- [ ] Ghi lại SIGNATURE: ________________

4. **Verify Signature**
```bash
curl -X POST http://192.168.100.173:8080/signing/verify \
  -H "Content-Type: application/json" \
  -d "{\"keygenSessionId\": \"$SESSION_ID\", \"message\": \"$MESSAGE\", \"signature\": \"$SIGNATURE\"}"
```
- [ ] Response status: 200 OK
- [ ] Response `valid`: true

**Result:** [ ] PASS  [ ] FAIL

**Notes:**
```
_________________________________________________________________
_________________________________________________________________
```

---

### TC-A02: Invalid KeyGen Session ID

| Field | Value |
|-------|-------|
| **ID** | TC-A02 |
| **Title** | Start Signing with Invalid Session ID |
| **Priority** | 🟡 High |
| **Precondition** | None |

**Steps:**

```bash
curl -X POST http://192.168.100.173:8080/signing/start \
  -H "Content-Type: application/json" \
  -d '{
    "keygenSessionId": "invalid_session_12345",
    "message": "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
    "signerIds": ["device1", "device2"]
  }'
```

**Expected:**
- [ ] Response status: 400 or 404
- [ ] Response contains error message about "session not found"

**Actual Response:**
```json

```

**Result:** [ ] PASS  [ ] FAIL

---

### TC-A03: Invalid Message Format (Not Hex)

| Field | Value |
|-------|-------|
| **ID** | TC-A03 |
| **Title** | Start Signing with Non-Hex Message |
| **Priority** | 🟡 High |
| **Precondition** | Valid KeyGen session |

**Steps:**

```bash
curl -X POST http://192.168.100.173:8080/signing/start \
  -H "Content-Type: application/json" \
  -d '{
    "keygenSessionId": "<valid_session_id>",
    "message": "this_is_not_hex_string_at_all!!",
    "signerIds": ["device1", "device2"]
  }'
```

**Expected:**
- [ ] Response status: 400
- [ ] Response contains error: "message must be hex-encoded"

**Actual Response:**
```json

```

**Result:** [ ] PASS  [ ] FAIL

---

### TC-A04: Invalid Message Length (Not 32 bytes)

| Field | Value |
|-------|-------|
| **ID** | TC-A04 |
| **Title** | Start Signing with Wrong Message Length |
| **Priority** | 🟡 High |
| **Precondition** | Valid KeyGen session |

**Steps:**

```bash
# Message only 16 bytes (32 hex chars) instead of 32 bytes (64 hex chars)
curl -X POST http://192.168.100.173:8080/signing/start \
  -H "Content-Type: application/json" \
  -d '{
    "keygenSessionId": "<valid_session_id>",
    "message": "0123456789abcdef0123456789abcdef",
    "signerIds": ["device1", "device2"]
  }'
```

**Expected:**
- [ ] Response status: 400
- [ ] Response contains error: "message must be 32 bytes"

**Actual Response:**
```json

```

**Result:** [ ] PASS  [ ] FAIL

---

### TC-A05: Not Enough Signers

| Field | Value |
|-------|-------|
| **ID** | TC-A05 |
| **Title** | Start Signing with Only 1 Signer (threshold=2) |
| **Priority** | 🟡 High |
| **Precondition** | Valid KeyGen session |

**Steps:**

```bash
curl -X POST http://192.168.100.173:8080/signing/start \
  -H "Content-Type: application/json" \
  -d '{
    "keygenSessionId": "<valid_session_id>",
    "message": "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
    "signerIds": ["device1"]
  }'
```

**Expected:**
- [ ] Response status: 400
- [ ] Response contains error: "signerIds must have at least 2 parties"

**Actual Response:**
```json

```

**Result:** [ ] PASS  [ ] FAIL

---

### TC-A06: Invalid Signer ID

| Field | Value |
|-------|-------|
| **ID** | TC-A06 |
| **Title** | Start Signing with Non-existent Signer |
| **Priority** | 🟡 High |
| **Precondition** | Valid KeyGen session with device1, device2, device3 |

**Steps:**

```bash
curl -X POST http://192.168.100.173:8080/signing/start \
  -H "Content-Type: application/json" \
  -d '{
    "keygenSessionId": "<valid_session_id>",
    "message": "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
    "signerIds": ["device1", "device999"]
  }'
```

**Expected:**
- [ ] Response status: 400
- [ ] Response contains error about signer not found

**Actual Response:**
```json

```

**Result:** [ ] PASS  [ ] FAIL

---

### TC-A07: Get Invalid Signing ID

| Field | Value |
|-------|-------|
| **ID** | TC-A07 |
| **Title** | Get Signature with Invalid Signing ID |
| **Priority** | 🟡 High |
| **Precondition** | None |

**Steps:**

```bash
curl http://192.168.100.173:8080/signing/invalid_signing_id/signature
```

**Expected:**
- [ ] Response status: 404
- [ ] Response contains error about signing not found

**Actual Response:**
```json

```

**Result:** [ ] PASS  [ ] FAIL

---

### TC-A08: Verify Invalid Signature

| Field | Value |
|-------|-------|
| **ID** | TC-A08 |
| **Title** | Verify with Tampered Signature |
| **Priority** | 🔴 Critical |
| **Precondition** | Valid KeyGen session, valid signature from TC-A01 |

**Steps:**

```bash
# Use a fake/tampered signature (change some characters)
curl -X POST http://192.168.100.173:8080/signing/verify \
  -H "Content-Type: application/json" \
  -d '{
    "keygenSessionId": "<valid_session_id>",
    "message": "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
    "signature": "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa00000000000000000000000000000000000000000000000000000000000000001b"
  }'
```

**Expected:**
- [ ] Response status: 200
- [ ] Response `valid`: false

**Actual Response:**
```json

```

**Result:** [ ] PASS  [ ] FAIL

---

### TC-A09: Verify with Wrong Message

| Field | Value |
|-------|-------|
| **ID** | TC-A09 |
| **Title** | Verify Signature with Different Message |
| **Priority** | 🔴 Critical |
| **Precondition** | Valid signature from TC-A01 |

**Steps:**

```bash
# Use the valid signature but with a different message
curl -X POST http://192.168.100.173:8080/signing/verify \
  -H "Content-Type: application/json" \
  -d '{
    "keygenSessionId": "<valid_session_id>",
    "message": "ffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffff",
    "signature": "<valid_signature_from_tc_a01>"
  }'
```

**Expected:**
- [ ] Response status: 200
- [ ] Response `valid`: false

**Actual Response:**
```json

```

**Result:** [ ] PASS  [ ] FAIL

---

### TC-A10: Multiple Signing Sessions

| Field | Value |
|-------|-------|
| **ID** | TC-A10 |
| **Title** | Create Multiple Signing Sessions for Same KeyGen |
| **Priority** | 🟢 Medium |
| **Precondition** | Valid KeyGen session |

**Steps:**

1. **First Signing**
```bash
MESSAGE1="1111111111111111111111111111111111111111111111111111111111111111"
curl -X POST http://192.168.100.173:8080/signing/start \
  -H "Content-Type: application/json" \
  -d "{\"keygenSessionId\": \"$SESSION_ID\", \"message\": \"$MESSAGE1\", \"signerIds\": [\"device1\", \"device2\"]}"
```
- [ ] Response status: 200
- [ ] Signing ID 1: ________________

2. **Second Signing (different message)**
```bash
MESSAGE2="2222222222222222222222222222222222222222222222222222222222222222"
curl -X POST http://192.168.100.173:8080/signing/start \
  -H "Content-Type: application/json" \
  -d "{\"keygenSessionId\": \"$SESSION_ID\", \"message\": \"$MESSAGE2\", \"signerIds\": [\"device1\", \"device2\"]}"
```
- [ ] Response status: 200
- [ ] Signing ID 2: ________________
- [ ] Signing ID 1 ≠ Signing ID 2

3. **Verify both signatures are different**
- [ ] Signature 1 ≠ Signature 2

**Result:** [ ] PASS  [ ] FAIL

---

## Section B: Android App Tests

### TC-B01: Navigate to Signing Screen

| Field | Value |
|-------|-------|
| **ID** | TC-B01 |
| **Title** | Navigate from Wallet to Signing Screen |
| **Priority** | 🟡 High |
| **Precondition** | App installed, KeyGen completed |

**Steps:**

1. Mở app
2. Đăng nhập (PIN/Biometric)
3. Từ Wallet Screen, nhấn nút "Sign"

**Expected:**
- [ ] Signing Screen hiển thị
- [ ] Input field cho message
- [ ] Nút "Sign Message"
- [ ] Hiển thị Ethereum address

**Screenshot:**
```
[Attach screenshot here]
```

**Result:** [ ] PASS  [ ] FAIL

---

### TC-B02: Sign Message - Happy Path

| Field | Value |
|-------|-------|
| **ID** | TC-B02 |
| **Title** | Sign a Message Successfully |
| **Priority** | 🔴 Critical |
| **Precondition** | KeyGen completed, on Signing Screen |

**Steps:**

1. Nhập message: "Hello World"
2. Nhấn "Sign Message"
3. Chờ signing hoàn thành

**Expected:**
- [ ] Loading indicator hiển thị
- [ ] Progress updates (0% → 100%)
- [ ] Không bị ANR (App Not Responding)
- [ ] Sau 30-60 giây: Success state
- [ ] Hiển thị signature (hex string)
- [ ] Có thể copy signature

**Time taken:** _______ seconds

**Screenshot (Success):**
```
[Attach screenshot here]
```

**Result:** [ ] PASS  [ ] FAIL

---

### TC-B03: Sign Message - Empty Input

| Field | Value |
|-------|-------|
| **ID** | TC-B03 |
| **Title** | Attempt to Sign Empty Message |
| **Priority** | 🟡 High |
| **Precondition** | On Signing Screen |

**Steps:**

1. Để trống input field
2. Nhấn "Sign Message"

**Expected:**
- [ ] Error message hiển thị: "Please enter a message to sign"
- [ ] Không gọi API

**Screenshot:**
```
[Attach screenshot here]
```

**Result:** [ ] PASS  [ ] FAIL

---

### TC-B04: Sign Message - No KeyGen

| Field | Value |
|-------|-------|
| **ID** | TC-B04 |
| **Title** | Attempt to Sign Without KeyGen |
| **Priority** | 🟡 High |
| **Precondition** | Fresh install, no KeyGen completed |

**Steps:**

1. Mở app (fresh install hoặc clear data)
2. Navigate to Signing Screen
3. Nhập message
4. Nhấn "Sign Message"

**Expected:**
- [ ] Error message: "No key share found. Please complete KeyGen first."
- [ ] Hoặc: Không thể access Signing Screen nếu chưa có key

**Screenshot:**
```
[Attach screenshot here]
```

**Result:** [ ] PASS  [ ] FAIL

---

### TC-B05: Sign Message - Backend Offline

| Field | Value |
|-------|-------|
| **ID** | TC-B05 |
| **Title** | Sign When Backend is Offline |
| **Priority** | 🟡 High |
| **Precondition** | Backend stopped |

**Steps:**

1. Stop backend: `Ctrl+C` trên terminal backend
2. Mở app, đi đến Signing Screen
3. Nhập message
4. Nhấn "Sign Message"

**Expected:**
- [ ] Error message về connection/network
- [ ] App không crash
- [ ] User có thể retry

**Screenshot:**
```
[Attach screenshot here]
```

**Result:** [ ] PASS  [ ] FAIL

---

### TC-B06: Sign Message - Network Timeout

| Field | Value |
|-------|-------|
| **ID** | TC-B06 |
| **Title** | Handle Network Timeout During Signing |
| **Priority** | 🟢 Medium |
| **Precondition** | Backend running but very slow |

**Steps:**

1. Bật airplane mode sau khi bắt đầu signing
2. Chờ timeout

**Expected:**
- [ ] Timeout error hiển thị
- [ ] App không crash
- [ ] User có thể retry

**Screenshot:**
```
[Attach screenshot here]
```

**Result:** [ ] PASS  [ ] FAIL

---

### TC-B07: Sign Multiple Messages

| Field | Value |
|-------|-------|
| **ID** | TC-B07 |
| **Title** | Sign Multiple Different Messages |
| **Priority** | 🟢 Medium |
| **Precondition** | KeyGen completed |

**Steps:**

1. Sign message 1: "First message"
   - [ ] Success
   - [ ] Signature 1: ________________

2. Sign message 2: "Second message"
   - [ ] Success
   - [ ] Signature 2: ________________

3. Sign message 3: "Third message"
   - [ ] Success
   - [ ] Signature 3: ________________

**Expected:**
- [ ] All 3 signatures are different
- [ ] All 3 operations complete successfully

**Result:** [ ] PASS  [ ] FAIL

---

### TC-B08: Copy Signature to Clipboard

| Field | Value |
|-------|-------|
| **ID** | TC-B08 |
| **Title** | Copy Signature After Signing |
| **Priority** | 🟢 Medium |
| **Precondition** | Signing completed successfully |

**Steps:**

1. Sau khi signing thành công
2. Nhấn vào signature hoặc nút copy (nếu có)
3. Paste vào app khác (Notes, etc.)

**Expected:**
- [ ] Signature được copy thành công
- [ ] Toast/Snackbar hiển thị "Copied"
- [ ] Paste ra đúng signature

**Result:** [ ] PASS  [ ] FAIL

---

### TC-B09: Signature Display Format

| Field | Value |
|-------|-------|
| **ID** | TC-B09 |
| **Title** | Verify Signature Display Format |
| **Priority** | 🟢 Medium |
| **Precondition** | Signing completed |

**Steps:**

1. Kiểm tra signature hiển thị

**Expected:**
- [ ] Signature có prefix "0x" (Ethereum format)
- [ ] Signature dài 130 chars (không tính 0x) hoặc 132 chars (có 0x)
- [ ] Chỉ chứa hex characters (0-9, a-f)

**Actual Signature:**
```
0x_______________________________________________________________
```

**Result:** [ ] PASS  [ ] FAIL

---

### TC-B10: Reset State After Signing

| Field | Value |
|-------|-------|
| **ID** | TC-B10 |
| **Title** | Reset/Clear After Signing |
| **Priority** | 🟢 Medium |
| **Precondition** | Signing completed |

**Steps:**

1. Sau khi signing thành công
2. Nhấn "Reset" hoặc navigate back và return

**Expected:**
- [ ] Input field được clear
- [ ] Signature không còn hiển thị
- [ ] Ready cho signing mới

**Result:** [ ] PASS  [ ] FAIL

---

## Section C: Integration Tests

### TC-C01: Full Flow - KeyGen to Signing to Verify

| Field | Value |
|-------|-------|
| **ID** | TC-C01 |
| **Title** | Complete End-to-End Flow |
| **Priority** | 🔴 Critical |
| **Precondition** | Fresh environment |

**Steps:**

1. **Clear all data**
   - [ ] Clear app data
   - [ ] Restart backend (để clear sessions)

2. **KeyGen trên Android**
   - [ ] Mở app
   - [ ] Setup PIN
   - [ ] Start KeyGen
   - [ ] Wait 2-3 minutes
   - [ ] KeyGen success
   - [ ] Ethereum address hiển thị: ________________

3. **Sign trên Android**
   - [ ] Navigate to Signing
   - [ ] Nhập message: "Integration Test"
   - [ ] Sign
   - [ ] Wait 30-60 seconds
   - [ ] Signature: ________________

4. **Verify bằng cURL**
```bash
curl -X POST http://192.168.100.173:8080/signing/verify \
  -H "Content-Type: application/json" \
  -d '{
    "keygenSessionId": "<session_from_step_2>",
    "message": "<hash_of_integration_test>",
    "signature": "<signature_from_step_3>"
  }'
```
   - [ ] Response `valid`: true

**Total time:** _______ minutes

**Result:** [ ] PASS  [ ] FAIL

---

### TC-C02: Signing with Different Signer Combinations

| Field | Value |
|-------|-------|
| **ID** | TC-C02 |
| **Title** | Test Different 2-of-3 Combinations |
| **Priority** | 🟢 Medium |
| **Precondition** | Completed KeyGen with device1, device2, device3 |

**Steps:**

```bash
MESSAGE="0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef"

# Combination 1: device1 + device2
curl -X POST http://192.168.100.173:8080/signing/start \
  -H "Content-Type: application/json" \
  -d "{\"keygenSessionId\": \"$SESSION_ID\", \"message\": \"$MESSAGE\", \"signerIds\": [\"device1\", \"device2\"]}"
```
- [ ] Success

```bash
# Combination 2: device1 + device3
curl -X POST http://192.168.100.173:8080/signing/start \
  -H "Content-Type: application/json" \
  -d "{\"keygenSessionId\": \"$SESSION_ID\", \"message\": \"$MESSAGE\", \"signerIds\": [\"device1\", \"device3\"]}"
```
- [ ] Success

```bash
# Combination 3: device2 + device3
curl -X POST http://192.168.100.173:8080/signing/start \
  -H "Content-Type: application/json" \
  -d "{\"keygenSessionId\": \"$SESSION_ID\", \"message\": \"$MESSAGE\", \"signerIds\": [\"device2\", \"device3\"]}"
```
- [ ] Success

**Expected:**
- [ ] All 3 combinations produce valid signatures
- [ ] All signatures verify successfully
- [ ] All signatures are DIFFERENT (different signers = different signature)

**Result:** [ ] PASS  [ ] FAIL

---

## Section D: Performance Tests

### TC-D01: Signing Time Measurement

| Field | Value |
|-------|-------|
| **ID** | TC-D01 |
| **Title** | Measure Signing Performance |
| **Priority** | 🟢 Medium |
| **Precondition** | Completed KeyGen |

**Steps:**

Run 5 signing operations and record time:

| # | Start Time | End Time | Duration |
|---|------------|----------|----------|
| 1 | __________ | ________ | ______s |
| 2 | __________ | ________ | ______s |
| 3 | __________ | ________ | ______s |
| 4 | __________ | ________ | ______s |
| 5 | __________ | ________ | ______s |

**Average:** _______ seconds

**Expected:**
- [ ] Average < 60 seconds
- [ ] No operation > 90 seconds

**Result:** [ ] PASS  [ ] FAIL

---

### TC-D02: UI Responsiveness During Signing

| Field | Value |
|-------|-------|
| **ID** | TC-D02 |
| **Title** | App Responsiveness During Long Operation |
| **Priority** | 🟡 High |
| **Precondition** | On Signing Screen |

**Steps:**

1. Start signing
2. Trong khi chờ, thử:
   - [ ] Scroll nếu có
   - [ ] Nhấn back button
   - [ ] Rotate device

**Expected:**
- [ ] App vẫn responsive
- [ ] Không có ANR dialog
- [ ] Progress indicator animating

**Result:** [ ] PASS  [ ] FAIL

---

## Section E: Ethereum Integration Tests

### TC-E01: Network Connection - Sepolia RPC

| Field | Value |
|-------|-------|
| **ID** | TC-E01 |
| **Title** | Connect to Sepolia Testnet RPC |
| **Priority** | 🔴 Critical |
| **Precondition** | Device has Internet connection |

**Steps:**

1. Mở app và đăng nhập
2. Navigate đến Wallet Screen
3. Observe network indicator

**Expected:**
- [ ] App kết nối thành công đến Sepolia RPC
- [ ] Không có error message về network
- [ ] Network name hiển thị: "Sepolia Testnet"

**Verify bằng cURL (từ máy tính):**
```bash
curl -X POST https://rpc.sepolia.org \
  -H "Content-Type: application/json" \
  -d '{"jsonrpc":"2.0","method":"eth_chainId","params":[],"id":1}'
```

**Expected Response:**
```json
{"jsonrpc":"2.0","id":1,"result":"0xaa36a7"}
```
- [ ] Chain ID = 0xaa36a7 (11155111 decimal)

**Result:** [ ] PASS  [ ] FAIL

**Notes:**
```
_________________________________________________________________
```

---

### TC-E02: Balance Display - Zero Balance

| Field | Value |
|-------|-------|
| **ID** | TC-E02 |
| **Title** | Display Balance for New Wallet (0 ETH) |
| **Priority** | 🔴 Critical |
| **Precondition** | KeyGen completed, new address with no ETH |

**Steps:**

1. Complete KeyGen để tạo address mới
2. Navigate đến Wallet Screen
3. Kiểm tra balance display

**Expected:**
- [ ] Balance hiển thị: "0 ETH" hoặc "0.000000 ETH"
- [ ] Không có loading spinner vô hạn
- [ ] Address hiển thị đầy đủ (0x...)

**Screenshot:**
```
[Attach screenshot here]
```

**Result:** [ ] PASS  [ ] FAIL

---

### TC-E03: Balance Display - With ETH

| Field | Value |
|-------|-------|
| **ID** | TC-E03 |
| **Title** | Display Balance After Receiving ETH |
| **Priority** | 🔴 Critical |
| **Precondition** | Address đã nhận ETH từ faucet |

**Steps:**

1. Copy address từ app
2. Dùng faucet để gửi test ETH (xem Prerequisites)
3. Chờ 1-2 phút để transaction confirm
4. Pull-to-refresh hoặc re-open Wallet Screen
5. Kiểm tra balance

**Wallet Address:** 0x________________

**Expected:**
- [ ] Balance cập nhật sau khi refresh
- [ ] Balance format đúng (e.g., "0.1 ETH")
- [ ] Decimal places hiển thị hợp lý (max 6-8 digits)

**Faucet Transaction Hash:** ________________
**Etherscan Link:** https://sepolia.etherscan.io/tx/________________

**Actual Balance:** _______ ETH

**Result:** [ ] PASS  [ ] FAIL

---

### TC-E04: Balance Refresh - Pull to Refresh

| Field | Value |
|-------|-------|
| **ID** | TC-E04 |
| **Title** | Refresh Balance with Swipe Gesture |
| **Priority** | 🟡 High |
| **Precondition** | On Wallet Screen |

**Steps:**

1. Kéo màn hình xuống (pull-to-refresh)
2. Observe loading indicator
3. Đợi balance update

**Expected:**
- [ ] Loading indicator hiển thị
- [ ] Balance được refresh
- [ ] Loading kết thúc trong vòng 5 giây

**Result:** [ ] PASS  [ ] FAIL

---

### TC-E05: Balance Refresh - Auto on Screen Open

| Field | Value |
|-------|-------|
| **ID** | TC-E05 |
| **Title** | Auto Refresh Balance When Opening Screen |
| **Priority** | 🟢 Medium |
| **Precondition** | KeyGen completed |

**Steps:**

1. Từ Signing Screen, navigate back to Wallet
2. Observe balance loading

**Expected:**
- [ ] Balance tự động refresh khi vào screen
- [ ] Hiển thị cached balance trước, update sau

**Result:** [ ] PASS  [ ] FAIL

---

### TC-E06: Send Transaction - UI Elements

| Field | Value |
|-------|-------|
| **ID** | TC-E06 |
| **Title** | Verify Send Screen UI Components |
| **Priority** | 🟡 High |
| **Precondition** | Navigate to Send Screen |

**Steps:**

1. Từ Wallet Screen, nhấn "Send" button
2. Kiểm tra các UI elements

**Expected:**
- [ ] Input field: Recipient Address (với hint "0x...")
- [ ] Input field: Amount (với ETH unit)
- [ ] Hiển thị current balance
- [ ] Hiển thị gas fee estimate
- [ ] Button: "Send" (disabled nếu invalid input)
- [ ] Button: "Back" hoặc navigation

**Screenshot:**
```
[Attach screenshot here]
```

**Result:** [ ] PASS  [ ] FAIL

---

### TC-E07: Send Transaction - Address Validation

| Field | Value |
|-------|-------|
| **ID** | TC-E07 |
| **Title** | Validate Recipient Address Format |
| **Priority** | 🟡 High |
| **Precondition** | On Send Screen |

**Test Cases:**

1. **Valid address**
   - Input: `0x742d35Cc6634C0532925a3b844Bc9e7595f00A1b`
   - [ ] Accepted, no error

2. **Invalid - Too short**
   - Input: `0x742d35Cc`
   - [ ] Error: "Invalid address format"

3. **Invalid - Missing 0x**
   - Input: `742d35Cc6634C0532925a3b844Bc9e7595f00A1b`
   - [ ] Error hoặc auto-add 0x prefix

4. **Invalid - Non-hex characters**
   - Input: `0xGGGGGGGGGGGGGGGGGGGGGGGGGGGGGGGGGGGGGGGG`
   - [ ] Error: "Invalid address"

5. **Own address (self-send)**
   - Input: App's own address
   - [ ] Warning hoặc allowed

**Result:** [ ] PASS  [ ] FAIL

---

### TC-E08: Send Transaction - Amount Validation

| Field | Value |
|-------|-------|
| **ID** | TC-E08 |
| **Title** | Validate Amount Input |
| **Priority** | 🟡 High |
| **Precondition** | On Send Screen, balance > 0 |

**Current Balance:** _______ ETH

**Test Cases:**

1. **Valid amount (less than balance)**
   - Balance: 0.1 ETH, Input: 0.05
   - [ ] Accepted

2. **Exact balance (should fail due to gas)**
   - Balance: 0.1 ETH, Input: 0.1
   - [ ] Error: "Insufficient balance for gas"

3. **More than balance**
   - Balance: 0.1 ETH, Input: 1.0
   - [ ] Error: "Insufficient balance"

4. **Zero amount**
   - Input: 0
   - [ ] Error: "Amount must be greater than 0"

5. **Negative amount**
   - Input: -0.1
   - [ ] Error hoặc không cho nhập

6. **Very small amount (wei level)**
   - Input: 0.000000001
   - [ ] Accepted (nhưng có thể warning về gas > amount)

**Result:** [ ] PASS  [ ] FAIL

---

### TC-E09: Send Transaction - Gas Estimation

| Field | Value |
|-------|-------|
| **ID** | TC-E09 |
| **Title** | Display Gas Fee Estimate |
| **Priority** | 🟢 Medium |
| **Precondition** | On Send Screen with valid inputs |

**Steps:**

1. Nhập valid recipient address
2. Nhập valid amount
3. Observe gas fee display

**Expected:**
- [ ] Gas fee estimate hiển thị
- [ ] Format: "~0.00042 ETH" hoặc tương tự
- [ ] Gas fee = 21,000 gas × gas price
- [ ] Total cost = amount + gas fee hiển thị

**Gas Fee Estimate:** _______ ETH
**Gas Price (from RPC):** _______ Gwei

**Verify Gas Price:**
```bash
curl -X POST https://rpc.sepolia.org \
  -H "Content-Type: application/json" \
  -d '{"jsonrpc":"2.0","method":"eth_gasPrice","params":[],"id":1}'
```

**Result:** [ ] PASS  [ ] FAIL

---

### TC-E10: Send Transaction - Happy Path

| Field | Value |
|-------|-------|
| **ID** | TC-E10 |
| **Title** | Complete Send Transaction Successfully |
| **Priority** | 🔴 Critical |
| **Precondition** | Balance > 0.01 ETH |

**Steps:**

1. Navigate đến Send Screen
2. Nhập recipient: `0x742d35Cc6634C0532925a3b844Bc9e7595f00A1b` (hoặc address test khác)
3. Nhập amount: 0.001 ETH
4. Nhấn "Send"
5. Xác nhận (nếu có confirmation dialog)
6. Đợi transaction

**Record:**
- Sender Address: 0x________________
- Recipient Address: 0x________________
- Amount: _______ ETH
- Gas Fee: _______ ETH

**Expected:**
- [ ] Loading indicator hiển thị
- [ ] Signing progress (0% → 100%)
- [ ] Transaction hash hiển thị
- [ ] Success message
- [ ] Balance giảm đúng (amount + gas)

**Transaction Hash:** 0x________________

**Verify trên Etherscan:**
https://sepolia.etherscan.io/tx/________________
- [ ] Transaction visible on Etherscan
- [ ] Status: Success
- [ ] From address matches
- [ ] To address matches
- [ ] Value matches

**Time taken:** _______ seconds

**Screenshot (Success):**
```
[Attach screenshot here]
```

**Result:** [ ] PASS  [ ] FAIL

---

### TC-E11: Send Transaction - Signing Flow

| Field | Value |
|-------|-------|
| **ID** | TC-E11 |
| **Title** | Verify TSS Signing During Transaction |
| **Priority** | 🔴 Critical |
| **Precondition** | Backend running, valid send inputs |

**Steps:**

1. Initiate send transaction
2. Observe signing process

**Expected:**
- [ ] App calls backend `/signing/start`
- [ ] Progress indicator shows signing progress
- [ ] TSS 2-of-3 signing completes
- [ ] Signature applied to transaction
- [ ] Transaction broadcasted after signing

**Backend Logs (check terminal):**
```
_________________________________________________________________
```

**Result:** [ ] PASS  [ ] FAIL

---

### TC-E12: Send Transaction - Insufficient Balance

| Field | Value |
|-------|-------|
| **ID** | TC-E12 |
| **Title** | Handle Insufficient Balance |
| **Priority** | 🟡 High |
| **Precondition** | Balance = 0 hoặc rất thấp |

**Steps:**

1. Navigate đến Send Screen với balance rất thấp
2. Nhập amount > balance
3. Nhấn "Send"

**Expected:**
- [ ] Error message rõ ràng: "Insufficient balance"
- [ ] Transaction không được gửi
- [ ] User có thể sửa amount

**Screenshot:**
```
[Attach screenshot here]
```

**Result:** [ ] PASS  [ ] FAIL

---

### TC-E13: Send Transaction - Network Error

| Field | Value |
|-------|-------|
| **ID** | TC-E13 |
| **Title** | Handle Network Error During Send |
| **Priority** | 🟡 High |
| **Precondition** | Valid send inputs |

**Steps:**

1. Nhập valid recipient và amount
2. Bật Airplane mode
3. Nhấn "Send"

**Expected:**
- [ ] Error message về network
- [ ] App không crash
- [ ] User có thể retry sau khi có network

**Screenshot:**
```
[Attach screenshot here]
```

**Result:** [ ] PASS  [ ] FAIL

---

### TC-E14: Send Transaction - Backend Offline (Signing Fails)

| Field | Value |
|-------|-------|
| **ID** | TC-E14 |
| **Title** | Handle Backend Unavailable During Signing |
| **Priority** | 🟡 High |
| **Precondition** | Stop backend before sending |

**Steps:**

1. Stop backend: `Ctrl+C`
2. Initiate send transaction
3. Observe error

**Expected:**
- [ ] Error message: "Cannot connect to signing server" hoặc tương tự
- [ ] Transaction không được broadcast
- [ ] App không crash
- [ ] User có thể retry

**Result:** [ ] PASS  [ ] FAIL

---

### TC-E15: Transaction History (if implemented)

| Field | Value |
|-------|-------|
| **ID** | TC-E15 |
| **Title** | View Transaction History |
| **Priority** | 🟢 Medium |
| **Precondition** | At least 1 completed transaction |

**Steps:**

1. Navigate đến Transaction History (nếu có)
2. Kiểm tra transactions

**Expected:**
- [ ] List các transactions hiển thị
- [ ] Mỗi transaction có: hash, amount, status
- [ ] Có thể tap để xem details

**Nếu chưa implement:**
- [ ] N/A - Feature not implemented

**Result:** [ ] PASS  [ ] FAIL  [ ] N/A

---

### TC-E16: View on Explorer

| Field | Value |
|-------|-------|
| **ID** | TC-E16 |
| **Title** | Open Transaction on Etherscan |
| **Priority** | 🟢 Medium |
| **Precondition** | Completed transaction |

**Steps:**

1. Sau transaction thành công
2. Tap vào transaction hash hoặc "View on Explorer" button

**Expected:**
- [ ] Browser mở với đúng URL
- [ ] URL format: https://sepolia.etherscan.io/tx/0x...
- [ ] Transaction details hiển thị trên Etherscan

**Result:** [ ] PASS  [ ] FAIL

---

### TC-E17: Address Copy

| Field | Value |
|-------|-------|
| **ID** | TC-E17 |
| **Title** | Copy Wallet Address |
| **Priority** | 🟢 Medium |
| **Precondition** | On Wallet Screen |

**Steps:**

1. Tap vào address hoặc copy button
2. Paste vào app khác

**Expected:**
- [ ] Address được copy thành công
- [ ] Toast: "Address copied"
- [ ] Paste ra đúng address (0x...)

**Result:** [ ] PASS  [ ] FAIL

---

### TC-E18: View Address on Explorer

| Field | Value |
|-------|-------|
| **ID** | TC-E18 |
| **Title** | Open Address on Etherscan |
| **Priority** | 🟢 Medium |
| **Precondition** | On Wallet Screen |

**Steps:**

1. Tap vào "View on Explorer" cho address

**Expected:**
- [ ] Browser mở: https://sepolia.etherscan.io/address/0x...
- [ ] Hiển thị balance và transaction history trên Etherscan

**Result:** [ ] PASS  [ ] FAIL

---

### TC-E19: Large Value Display

| Field | Value |
|-------|-------|
| **ID** | TC-E19 |
| **Title** | Display Large ETH Values |
| **Priority** | 🟢 Medium |
| **Precondition** | Balance có nhiều ETH (test với mock nếu cần) |

**Test Cases:**

1. Balance: 0.000000001 ETH (1 gwei)
   - [ ] Hiển thị đúng format

2. Balance: 1.234567890123456789 ETH
   - [ ] Truncated hợp lý (max 8 decimals)

3. Balance: 1000000 ETH (1M)
   - [ ] Format: "1,000,000 ETH" hoặc "1M ETH"

**Result:** [ ] PASS  [ ] FAIL

---

### TC-E20: Wei Conversion

| Field | Value |
|-------|-------|
| **ID** | TC-E20 |
| **Title** | Verify Wei to ETH Conversion |
| **Priority** | 🔴 Critical |
| **Precondition** | Balance với known value |

**Steps:**

1. Kiểm tra balance trên Etherscan (in Wei)
2. So sánh với balance trong app (in ETH)

**Conversion Formula:** 1 ETH = 10^18 Wei

**Test:**
- Etherscan Wei: ________________
- Expected ETH: ________________ (Wei ÷ 10^18)
- App ETH: ________________
- [ ] Match

**Result:** [ ] PASS  [ ] FAIL

---

## Section F: Full E2E Flow Tests (Ethereum)

### TC-F01: Complete Ethereum Flow

| Field | Value |
|-------|-------|
| **ID** | TC-F01 |
| **Title** | Full Ethereum Transaction E2E |
| **Priority** | 🔴 Critical |
| **Precondition** | Fresh environment |

**Steps:**

1. **Clear Data**
   - [ ] Clear app data
   - [ ] Restart backend

2. **Setup**
   - [ ] Mở app
   - [ ] Setup PIN
   - [ ] Complete KeyGen (2-3 min)
   - [ ] Ethereum address: 0x________________

3. **Get Test ETH**
   - [ ] Copy address từ app
   - [ ] Request từ faucet
   - [ ] Faucet TX: 0x________________
   - [ ] Wait 1-2 min
   - [ ] Refresh balance
   - [ ] Balance: _______ ETH

4. **Send Transaction**
   - [ ] Navigate to Send
   - [ ] Recipient: 0x________________ (faucet address hoặc test address)
   - [ ] Amount: 0.001 ETH
   - [ ] Confirm & Send
   - [ ] Wait for signing + broadcast
   - [ ] TX Hash: 0x________________

5. **Verify on Etherscan**
   - [ ] https://sepolia.etherscan.io/tx/[hash]
   - [ ] Status: Success
   - [ ] Value: 0.001 ETH

6. **Check Updated Balance**
   - [ ] Refresh Wallet
   - [ ] Balance giảm đúng (amount + gas)
   - [ ] New balance: _______ ETH

**Total Time:** _______ minutes

**Result:** [ ] PASS  [ ] FAIL

**Notes:**
```
_________________________________________________________________
_________________________________________________________________
```

---

### TC-F02: Multiple Transactions

| Field | Value |
|-------|-------|
| **ID** | TC-F02 |
| **Title** | Send Multiple Consecutive Transactions |
| **Priority** | 🟢 Medium |
| **Precondition** | Balance > 0.01 ETH |

**Steps:**

1. **Transaction 1**
   - Amount: 0.001 ETH
   - TX: 0x________________
   - [ ] Success

2. **Transaction 2** (ngay sau TX 1)
   - Amount: 0.001 ETH
   - TX: 0x________________
   - [ ] Success

3. **Transaction 3**
   - Amount: 0.001 ETH
   - TX: 0x________________
   - [ ] Success

**Expected:**
- [ ] All transactions succeed
- [ ] Nonce tăng đúng (n, n+1, n+2)
- [ ] Balance cuối = Balance đầu - (3 × 0.001) - (3 × gas)

**Result:** [ ] PASS  [ ] FAIL

---

## Test Summary

### Test Results Overview

| Section | Total | Passed | Failed | Blocked |
|---------|-------|--------|--------|---------|
| A: API Tests | 10 | _____ | _____ | _____ |
| B: Android Tests | 10 | _____ | _____ | _____ |
| C: Integration | 2 | _____ | _____ | _____ |
| D: Performance | 2 | _____ | _____ | _____ |
| E: Ethereum | 20 | _____ | _____ | _____ |
| F: E2E Ethereum | 2 | _____ | _____ | _____ |
| **Total** | **46** | _____ | _____ | _____ |

### Critical Tests Status

| Test ID | Title | Status |
|---------|-------|--------|
| TC-A01 | Complete Signing Flow | [ ] PASS [ ] FAIL |
| TC-A08 | Verify Invalid Signature | [ ] PASS [ ] FAIL |
| TC-A09 | Verify Wrong Message | [ ] PASS [ ] FAIL |
| TC-B02 | Sign Message - Happy Path | [ ] PASS [ ] FAIL |
| TC-C01 | Full E2E Flow | [ ] PASS [ ] FAIL |
| TC-E01 | Network Connection - Sepolia RPC | [ ] PASS [ ] FAIL |
| TC-E03 | Balance Display - With ETH | [ ] PASS [ ] FAIL |
| TC-E10 | Send Transaction - Happy Path | [ ] PASS [ ] FAIL |
| TC-E11 | TSS Signing During Transaction | [ ] PASS [ ] FAIL |
| TC-E20 | Wei Conversion | [ ] PASS [ ] FAIL |
| TC-F01 | Full Ethereum Transaction E2E | [ ] PASS [ ] FAIL |

### Issues Found

| # | Test ID | Description | Severity | Status |
|---|---------|-------------|----------|--------|
| 1 | _______ | ________________________________ | High/Med/Low | Open/Fixed |
| 2 | _______ | ________________________________ | High/Med/Low | Open/Fixed |
| 3 | _______ | ________________________________ | High/Med/Low | Open/Fixed |

### Sign-off

| Role | Name | Date | Signature |
|------|------|------|-----------|
| Tester | _____________ | _________ | _________ |
| Developer | _____________ | _________ | _________ |
| QA Lead | _____________ | _________ | _________ |

---

## Appendix: Quick Test Script

```bash
#!/bin/bash
# quick_test.sh - Run all API tests quickly

BASE_URL="http://192.168.100.173:8080"

echo "=== TSS Signing Quick Test ==="
echo "Starting at $(date)"
echo ""

# 1. Health
echo "1. Health Check..."
curl -s $BASE_URL/health | jq .
echo ""

# 2. KeyGen
echo "2. KeyGen (wait 2-3 min)..."
KEYGEN=$(curl -s -X POST $BASE_URL/keygen/start \
  -H "Content-Type: application/json" \
  -d '{"threshold":2,"parties":3,"partyIds":["device1","device2","device3"]}')
echo $KEYGEN | jq .
SESSION_ID=$(echo $KEYGEN | jq -r '.sessionId')
echo "Session: $SESSION_ID"
echo ""

# 3. Signing
MESSAGE="0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef"
echo "3. Signing (wait 30-60s)..."
SIGNING=$(curl -s -X POST $BASE_URL/signing/start \
  -H "Content-Type: application/json" \
  -d "{\"keygenSessionId\":\"$SESSION_ID\",\"message\":\"$MESSAGE\",\"signerIds\":[\"device1\",\"device2\"]}")
echo $SIGNING | jq .
SIGNING_ID=$(echo $SIGNING | jq -r '.signingId')
echo ""

# 4. Get Signature
echo "4. Get Signature..."
SIG=$(curl -s $BASE_URL/signing/$SIGNING_ID/signature)
echo $SIG | jq .
SIGNATURE=$(echo $SIG | jq -r '.signature')
echo ""

# 5. Verify
echo "5. Verify..."
curl -s -X POST $BASE_URL/signing/verify \
  -H "Content-Type: application/json" \
  -d "{\"keygenSessionId\":\"$SESSION_ID\",\"message\":\"$MESSAGE\",\"signature\":\"$SIGNATURE\"}" | jq .
echo ""

echo "=== Complete at $(date) ==="
```

---

**End of Test Cases Document**
