package com.kitsuno.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.AuthorityUtils;

import static org.assertj.core.api.Assertions.assertThat;

class ApiKeyAuthenticationTest {

    @Test
    void testPrincipalAndNameAreTheApiKey() {
        ApiKeyAuthentication authentication = new ApiKeyAuthentication("key-123", AuthorityUtils.NO_AUTHORITIES);

        assertThat(authentication.getPrincipal()).isEqualTo("key-123");
        assertThat(authentication.getName()).isEqualTo("key-123");
    }

    @Test
    void testThereAreNoCredentials() {
        ApiKeyAuthentication authentication = new ApiKeyAuthentication("key-123", AuthorityUtils.NO_AUTHORITIES);

        assertThat(authentication.getCredentials()).isNull();
    }

    @Test
    void testTheTokenIsAuthenticatedFromTheStart() {
        ApiKeyAuthentication authentication = new ApiKeyAuthentication("key-123", AuthorityUtils.NO_AUTHORITIES);

        assertThat(authentication.isAuthenticated()).isTrue();
    }

    @Test
    void testNoAuthorities() {
        ApiKeyAuthentication authentication = new ApiKeyAuthentication("key-123", AuthorityUtils.NO_AUTHORITIES);

        assertThat(authentication.getAuthorities()).isEmpty();
    }

    @Test
    void testAuthoritiesArePassedThrough() {
        ApiKeyAuthentication authentication = new ApiKeyAuthentication("key-123",
                AuthorityUtils.createAuthorityList("ROLE_API"));

        assertThat(authentication.getAuthorities()).extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_API");
    }
}