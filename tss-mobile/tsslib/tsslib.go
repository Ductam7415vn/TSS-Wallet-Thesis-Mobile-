// Package tsslib provides Go bindings for TSS operations
// This package is designed to be compiled with gomobile bind
//
// Build instructions:
//   1. Install gomobile: go install golang.org/x/mobile/cmd/gomobile@latest
//   2. Initialize gomobile: gomobile init
//   3. Build AAR: gomobile bind -target=android -o tsslib.aar ./tsslib
//
// The generated tsslib.aar should be placed in app/libs/ and added to build.gradle
package tsslib

import (
	"encoding/base64"
	"encoding/json"
	"errors"
	"sync"
)

// ============================================================
// SESSION MANAGEMENT
// ============================================================

// Session represents an active TSS session
type Session struct {
	SessionID    string
	PartyID      string
	PartyIDs     []string
	Threshold    int
	TotalParties int
	SessionType  string // "keygen" or "signing"
	State        string // "idle", "in_progress", "completed", "failed"

	// Internal state (not exported to mobile)
	// When tss-lib is integrated, these will hold the actual party state
	mu sync.Mutex
}

// Global session store
var (
	sessions   = make(map[string]*Session)
	sessionsMu sync.RWMutex
)

// ============================================================
// KEYGEN API
// ============================================================

// KeyGenConfig contains configuration for key generation
type KeyGenConfig struct {
	SessionID    string
	PartyID      string
	PartyIDs     string // JSON array of party IDs
	Threshold    int
	TotalParties int
}

// KeyGenResult contains the result of key generation
type KeyGenResult struct {
	ShareData  string // Base64 encoded share data
	PublicKey  string // Base64 encoded public key
	EthAddress string // Ethereum address derived from public key
}

// StartKeyGen initializes a new key generation session
// Returns session ID on success, error message on failure
func StartKeyGen(config *KeyGenConfig) (string, error) {
	if config == nil {
		return "", errors.New("config is nil")
	}

	// Parse party IDs
	var partyIDs []string
	if err := json.Unmarshal([]byte(config.PartyIDs), &partyIDs); err != nil {
		return "", errors.New("invalid partyIDs JSON: " + err.Error())
	}

	// Validate config
	if config.Threshold < 1 || config.Threshold > config.TotalParties {
		return "", errors.New("invalid threshold")
	}
	if len(partyIDs) != config.TotalParties {
		return "", errors.New("partyIDs count doesn't match totalParties")
	}

	// Create session
	session := &Session{
		SessionID:    config.SessionID,
		PartyID:      config.PartyID,
		PartyIDs:     partyIDs,
		Threshold:    config.Threshold,
		TotalParties: config.TotalParties,
		SessionType:  "keygen",
		State:        "idle",
	}

	// Store session
	sessionsMu.Lock()
	sessions[session.SessionID] = session
	sessionsMu.Unlock()

	// TODO: When tss-lib is integrated:
	// 1. Initialize tss-lib party
	// 2. Create local party with partyID
	// 3. Set up message channels

	return session.SessionID, nil
}

// ProcessKeyGenMessage processes an incoming message during key generation
// Returns outgoing messages as JSON array, or error
func ProcessKeyGenMessage(sessionID string, messageBase64 string) (string, error) {
	sessionsMu.RLock()
	session, exists := sessions[sessionID]
	sessionsMu.RUnlock()

	if !exists {
		return "", errors.New("session not found: " + sessionID)
	}

	session.mu.Lock()
	defer session.mu.Unlock()

	if session.State == "completed" || session.State == "failed" {
		return "", errors.New("session already finished")
	}

	session.State = "in_progress"

	// Decode message
	_, err := base64.StdEncoding.DecodeString(messageBase64)
	if err != nil {
		return "", errors.New("invalid base64 message: " + err.Error())
	}

	// TODO: When tss-lib is integrated:
	// 1. Unmarshal message to tss-lib message type
	// 2. Feed to local party
	// 3. Collect outgoing messages
	// 4. Return as JSON array of base64 strings

	// For now, return empty array (placeholder)
	return "[]", nil
}

// IsKeyGenComplete checks if key generation is complete
func IsKeyGenComplete(sessionID string) (bool, error) {
	sessionsMu.RLock()
	session, exists := sessions[sessionID]
	sessionsMu.RUnlock()

	if !exists {
		return false, errors.New("session not found: " + sessionID)
	}

	return session.State == "completed", nil
}

// GetKeyGenResult retrieves the key generation result
func GetKeyGenResult(sessionID string) (*KeyGenResult, error) {
	sessionsMu.RLock()
	session, exists := sessions[sessionID]
	sessionsMu.RUnlock()

	if !exists {
		return nil, errors.New("session not found: " + sessionID)
	}

	if session.State != "completed" {
		return nil, errors.New("keygen not complete")
	}

	// TODO: When tss-lib is integrated:
	// 1. Extract share data from local party
	// 2. Get public key
	// 3. Derive Ethereum address

	// Placeholder result
	return &KeyGenResult{
		ShareData:  "",
		PublicKey:  "",
		EthAddress: "",
	}, nil
}

// ============================================================
// SIGNING API
// ============================================================

// SigningConfig contains configuration for signing
type SigningConfig struct {
	SessionID    string
	PartyID      string
	PartyIDs     string // JSON array of party IDs
	Threshold    int
	ShareData    string // Base64 encoded share from keygen
	MessageHash  string // Base64 encoded 32-byte hash to sign
}

// SignatureResult contains the signing result
type SignatureResult struct {
	R         string // Hex encoded R component
	S         string // Hex encoded S component
	V         int    // Recovery ID
	Signature string // Combined signature (r + s + v)
}

// StartSigning initializes a new signing session
func StartSigning(config *SigningConfig) (string, error) {
	if config == nil {
		return "", errors.New("config is nil")
	}

	// Parse party IDs
	var partyIDs []string
	if err := json.Unmarshal([]byte(config.PartyIDs), &partyIDs); err != nil {
		return "", errors.New("invalid partyIDs JSON: " + err.Error())
	}

	// Validate share data
	if config.ShareData == "" {
		return "", errors.New("shareData is required")
	}

	// Validate message hash (should be 32 bytes)
	hashBytes, err := base64.StdEncoding.DecodeString(config.MessageHash)
	if err != nil {
		return "", errors.New("invalid messageHash base64: " + err.Error())
	}
	if len(hashBytes) != 32 {
		return "", errors.New("messageHash must be 32 bytes")
	}

	// Create session
	session := &Session{
		SessionID:    config.SessionID,
		PartyID:      config.PartyID,
		PartyIDs:     partyIDs,
		Threshold:    config.Threshold,
		TotalParties: len(partyIDs),
		SessionType:  "signing",
		State:        "idle",
	}

	// Store session
	sessionsMu.Lock()
	sessions[session.SessionID] = session
	sessionsMu.Unlock()

	// TODO: When tss-lib is integrated:
	// 1. Load share data
	// 2. Initialize signing party
	// 3. Set message hash

	return session.SessionID, nil
}

// ProcessSigningMessage processes an incoming message during signing
func ProcessSigningMessage(sessionID string, messageBase64 string) (string, error) {
	sessionsMu.RLock()
	session, exists := sessions[sessionID]
	sessionsMu.RUnlock()

	if !exists {
		return "", errors.New("session not found: " + sessionID)
	}

	session.mu.Lock()
	defer session.mu.Unlock()

	if session.State == "completed" || session.State == "failed" {
		return "", errors.New("session already finished")
	}

	session.State = "in_progress"

	// Decode message
	_, err := base64.StdEncoding.DecodeString(messageBase64)
	if err != nil {
		return "", errors.New("invalid base64 message: " + err.Error())
	}

	// TODO: When tss-lib is integrated:
	// 1. Unmarshal message
	// 2. Feed to signing party
	// 3. Return outgoing messages

	return "[]", nil
}

// IsSigningComplete checks if signing is complete
func IsSigningComplete(sessionID string) (bool, error) {
	sessionsMu.RLock()
	session, exists := sessions[sessionID]
	sessionsMu.RUnlock()

	if !exists {
		return false, errors.New("session not found: " + sessionID)
	}

	return session.State == "completed", nil
}

// GetSigningResult retrieves the signing result
func GetSigningResult(sessionID string) (*SignatureResult, error) {
	sessionsMu.RLock()
	session, exists := sessions[sessionID]
	sessionsMu.RUnlock()

	if !exists {
		return nil, errors.New("session not found: " + sessionID)
	}

	if session.State != "completed" {
		return nil, errors.New("signing not complete")
	}

	// TODO: When tss-lib is integrated:
	// 1. Extract signature components from signing output
	// 2. Format as r, s, v

	return &SignatureResult{
		R:         "",
		S:         "",
		V:         0,
		Signature: "",
	}, nil
}

// ============================================================
// SESSION MANAGEMENT
// ============================================================

// CancelSession cancels an active session
func CancelSession(sessionID string) error {
	sessionsMu.Lock()
	defer sessionsMu.Unlock()

	session, exists := sessions[sessionID]
	if !exists {
		return errors.New("session not found: " + sessionID)
	}

	session.State = "failed"
	delete(sessions, sessionID)

	return nil
}

// CleanupSessions removes old/stale sessions
func CleanupSessions() {
	sessionsMu.Lock()
	defer sessionsMu.Unlock()

	// In a real implementation, track creation time and remove old ones
	for id, session := range sessions {
		if session.State == "completed" || session.State == "failed" {
			delete(sessions, id)
		}
	}
}

// GetSessionState returns the current state of a session
func GetSessionState(sessionID string) (string, error) {
	sessionsMu.RLock()
	session, exists := sessions[sessionID]
	sessionsMu.RUnlock()

	if !exists {
		return "", errors.New("session not found: " + sessionID)
	}

	return session.State, nil
}

// ============================================================
// CRYPTO UTILITIES (for E2E encryption)
// ============================================================

// GenerateKeyPair generates a new X25519 key pair for E2E encryption
// Returns public key (base64) and private key (base64)
func GenerateKeyPair() (publicKey string, privateKey string, err error) {
	// TODO: Implement X25519 key generation
	// For now, placeholder
	return "", "", errors.New("not implemented - use Android's native crypto")
}

// ComputeSharedSecret computes ECDH shared secret
func ComputeSharedSecret(privateKeyBase64 string, peerPublicKeyBase64 string) (string, error) {
	// TODO: Implement X25519 ECDH
	return "", errors.New("not implemented - use Android's native crypto")
}

// ============================================================
// VERSION INFO
// ============================================================

// Version returns the library version
func Version() string {
	return "0.1.0-placeholder"
}

// IsReady returns true if the library is properly initialized
func IsReady() bool {
	// TODO: Check if tss-lib is properly initialized
	return true
}
