package com.example.holiday.credentials

import com.example.holiday.config.ApiKeyCredentials
import com.example.holiday.config.CredentialConfig
import com.example.holiday.config.ServiceAccountCredentials
import java.nio.file.Files
import java.nio.file.InvalidPathException
import java.nio.file.Path
import java.nio.file.Paths

/**
 * Utility responsible for resolving credential material from configuration or
 * environment variables with validation. Supports both API key and service
 * account strategies defined in [CredentialConfig].
 */
object CredentialLoader {

    /**
     * Resolve credentials according to the strategy defined in [config].
     */
    fun resolve(config: CredentialConfig): ResolvedCredentials = when (config.strategy) {
        CredentialConfig.Strategy.API_KEY ->
            ResolvedCredentials.ApiKey(loadApiKey(requireNotNull(config.apiKey)))

        CredentialConfig.Strategy.SERVICE_ACCOUNT ->
            ResolvedCredentials.ServiceAccount(loadServiceAccount(requireNotNull(config.serviceAccount)))
    }

    /**
     * Resolve the API key value either from the configuration value or a
     * referenced environment variable.
     *
     * @throws IllegalArgumentException when no key can be located.
     */
    fun loadApiKey(credentials: ApiKeyCredentials): String {
        val explicitValue = credentials.value?.takeIf { it.isNotBlank() }
        val envValue = System.getenv(credentials.environmentVariable)?.takeIf { it.isNotBlank() }
        val resolved = explicitValue ?: envValue

        require(!resolved.isNullOrBlank()) {
            "Google API key not provided. Set a value explicitly or via ${credentials.environmentVariable}."
        }

        return resolved
    }

    /**
     * Resolve the service account credential file path either from
     * configuration or an environment variable. Ensures the path refers to a
     * readable file.
     *
     * @throws IllegalArgumentException when the file cannot be determined or
     * does not pass validation.
     */
    fun loadServiceAccount(credentials: ServiceAccountCredentials): Path {
        val envValue = System.getenv(credentials.environmentVariable)?.takeIf { it.isNotBlank() }
        val envPath = envValue?.let {
            try {
                Paths.get(it)
            } catch (ex: InvalidPathException) {
                throw IllegalArgumentException(
                    "Environment variable ${credentials.environmentVariable} does not contain a valid path.",
                    ex
                )
            }
        }

        val resolvedPath = credentials.credentialsFile ?: envPath

        requireNotNull(resolvedPath) {
            "Service account credentials file not provided. " +
                "Set a path explicitly or via ${credentials.environmentVariable}."
        }

        validateServiceAccountPath(resolvedPath)
        return resolvedPath.toAbsolutePath().normalize()
    }

    private fun validateServiceAccountPath(path: Path) {
        require(Files.exists(path)) {
            "Service account credentials file does not exist at $path."
        }
        require(Files.isRegularFile(path)) {
            "Service account credentials path must point to a regular file: $path."
        }
        require(Files.isReadable(path)) {
            "Service account credentials file is not readable: $path."
        }
    }

    /**
     * Resolved credential material ready for use by HTTP clients.
     */
    sealed class ResolvedCredentials {
        data class ApiKey(val value: String) : ResolvedCredentials()
        data class ServiceAccount(val credentialsPath: Path) : ResolvedCredentials()
    }
}
