#!/bin/bash
# calculate_hash.sh - Calculate Ethereum personal_sign message hash
# Usage: ./calculate_hash.sh "your message"

MESSAGE="${1:-oke}"
LENGTH=${#MESSAGE}

echo "=== Ethereum Message Hash Calculator ==="
echo "Message: $MESSAGE"
echo "Length: $LENGTH"
echo ""

# The prefix for Ethereum personal_sign
# \x19Ethereum Signed Message:\n + length + message
PREFIX="\x19Ethereum Signed Message:\n${LENGTH}"
FULL_MESSAGE="${PREFIX}${MESSAGE}"

echo "Full message (with prefix):"
echo "\\x19Ethereum Signed Message:\\n${LENGTH}${MESSAGE}"
echo ""

# Note: This requires a tool that can compute keccak256
# You can use one of these methods:

echo "=== Method 1: Use Python (if available) ==="
echo "Run this Python code:"
echo ""
cat << 'PYTHON'
from Crypto.Hash import keccak
message = "oke"
prefix = f"\x19Ethereum Signed Message:\n{len(message)}"
full_message = prefix + message
k = keccak.new(digest_bits=256)
k.update(full_message.encode())
print(f"Hash: {k.hexdigest()}")
PYTHON
echo ""

echo "=== Method 2: Use Node.js (if available) ==="
echo "Run this Node.js code:"
echo ""
cat << 'NODEJS'
const { keccak256 } = require('js-sha3');
const message = "oke";
const prefix = `\x19Ethereum Signed Message:\n${message.length}`;
const fullMessage = prefix + message;
const hash = keccak256(fullMessage);
console.log("Hash:", hash);
NODEJS
echo ""

echo "=== Method 3: Use online tool ==="
echo "1. Go to: https://emn178.github.io/online-tools/keccak_256.html"
echo "2. Select 'Input type: Text'"
echo "3. Enter: \\x19Ethereum Signed Message:\\n3oke"
echo "   (Note: \\x19 is the actual hex character, code 25)"
echo ""

echo "=== For testing with backend ==="
echo "Once you have the hash, run:"
echo ""
echo 'curl -X POST http://192.168.100.171:8080/signing/verify \'
echo '  -H "Content-Type: application/json" \'
echo '  -d '"'"'{"keygenSessionId": "YOUR_SESSION_ID", "message": "YOUR_HASH", "signature": "YOUR_SIGNATURE"}'"'"
