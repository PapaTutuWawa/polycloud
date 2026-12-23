package me.polynom.polycloud.apps.auth.oidc.rest

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty

/**
 * Response returned by the OIDC IDP upon discovery.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
data class OIDCDiscoveryResponse(
    /** The endpoint to send auth requests to. */
    @JsonProperty("authorization_endpoint")
    val authorizationEndpoint: String,
    /** The endpoint to perform code->token exchanges. */
    @JsonProperty("token_endpoint")
    val tokenEndpoint: String,
    /** The endpoint holding the JWKS keypair. */
    @JsonProperty("jwks_uri")
    val jwksUri: String,
    /** The issuer of the IDP. */
    val issuer: String,
)
