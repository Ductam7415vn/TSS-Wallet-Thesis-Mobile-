package com.threshwallet.app.config

/**
 * Centralized configuration for TSS Wallet
 * Update BACKEND_URL based on your setup
 *
 * Compatible with Backend v4.0.0-Production
 */
object AppConfig {
    // Backend version compatibility
    const val COMPATIBLE_BACKEND_VERSION = "4.0.0"

    // For emulator: use 10.0.2.2 to access host machine
    // For real device: use your actual machine IP
//    const val BACKEND_URL = "http://10.0.2.2:8080"  // For emulator
    const val BACKEND_URL = "http://192.168.100.171:8080"  // For real device

    // TSS Configuration
    const val DEFAULT_THRESHOLD = 2
    const val DEFAULT_PARTIES = 3
    const val DEFAULT_PARTY_IDS = "device1,device2,device3"
    const val DEFAULT_PARTY_ID = "device1"  // This device's party ID

    // Network timeouts (milliseconds)
    // KeyGen takes 2-3 minutes, Signing takes 30-60 seconds
    const val CONNECT_TIMEOUT = 30_000L      // 30 seconds to connect
    const val READ_TIMEOUT = 300_000L        // 5 minutes for KeyGen
    const val WRITE_TIMEOUT = 60_000L        // 1 minute for write

    // Polling
    const val POLL_INTERVAL_MS = 500L
    const val POLL_TIMEOUT_MS = 300_000L  // 5 minutes

    /**
     * Ethereum Network Configuration
     * Supports multiple networks as per Backend v4.0.0
     */
    object Ethereum {
        // ============================================================================
        // NETWORK DEFINITIONS (Backend v4.0.0 supported networks)
        // ============================================================================

        /**
         * Network configuration data class
         */
        data class NetworkConfig(
            val chainId: Long,
            val name: String,
            val rpcUrl: String,
            val explorerUrl: String,
            val isTestnet: Boolean
        )

        // Sepolia Testnet (Primary for development)
        val SEPOLIA = NetworkConfig(
            chainId = 11155111L,
            name = "Sepolia Testnet",
            rpcUrl = "https://eth-sepolia.g.alchemy.com/v2/RwdpAz6p_MKt4rStdvHj9",
            explorerUrl = "https://sepolia.etherscan.io",
            isTestnet = true
        )

        // Goerli Testnet (Deprecated but still supported)
        val GOERLI = NetworkConfig(
            chainId = 5L,
            name = "Goerli Testnet",
            rpcUrl = "https://rpc.ankr.com/eth_goerli",
            explorerUrl = "https://goerli.etherscan.io",
            isTestnet = true
        )

        // Ethereum Mainnet (Production - use with caution!)
        val MAINNET = NetworkConfig(
            chainId = 1L,
            name = "Ethereum Mainnet",
            rpcUrl = "https://eth.llamarpc.com",
            explorerUrl = "https://etherscan.io",
            isTestnet = false
        )

        // All supported networks
        val SUPPORTED_NETWORKS = listOf(SEPOLIA, GOERLI, MAINNET)

        // ============================================================================
        // CURRENT ACTIVE NETWORK (Change this to switch networks)
        // ============================================================================
        val CURRENT_NETWORK = SEPOLIA  // Default to Sepolia for safety

        // Convenience accessors for current network
        val CHAIN_ID: Long get() = CURRENT_NETWORK.chainId
        val NETWORK_NAME: String get() = CURRENT_NETWORK.name
        val RPC_URL: String get() = CURRENT_NETWORK.rpcUrl
        val EXPLORER_URL: String get() = CURRENT_NETWORK.explorerUrl

        // Legacy constants (for backward compatibility)
        const val SEPOLIA_CHAIN_ID = 11155111L
        const val SEPOLIA_RPC_URL = "https://eth-sepolia.g.alchemy.com/v2/RwdpAz6p_MKt4rStdvHj9"

        // ============================================================================
        // GAS SETTINGS
        // ============================================================================
        const val DEFAULT_GAS_LIMIT_ETH_TRANSFER = 21_000L
        const val DEFAULT_GAS_LIMIT_CONTRACT = 100_000L
        const val DEFAULT_GAS_PRICE_GWEI = 20L  // 20 Gwei

        // ============================================================================
        // TRANSACTION SETTINGS
        // ============================================================================
        const val CONFIRMATION_BLOCKS = 1
        const val TX_POLL_INTERVAL_MS = 3_000L
        const val TX_TIMEOUT_MS = 120_000L  // 2 minutes

        // ============================================================================
        // HELPER FUNCTIONS
        // ============================================================================

        /**
         * Get network by chain ID
         */
        fun getNetworkByChainId(chainId: Long): NetworkConfig? {
            return SUPPORTED_NETWORKS.find { it.chainId == chainId }
        }

        /**
         * Get explorer URL for transaction
         */
        fun getTransactionUrl(txHash: String, network: NetworkConfig = CURRENT_NETWORK): String {
            return "${network.explorerUrl}/tx/$txHash"
        }

        /**
         * Get explorer URL for address
         */
        fun getAddressUrl(address: String, network: NetworkConfig = CURRENT_NETWORK): String {
            return "${network.explorerUrl}/address/$address"
        }
    }
}
