package com.bookit.Api.config.Security;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@Component
public class JWTGenerator {

    private Key key;
    private long jwtExpiration;
    private long refreshExpiration;

    public long getJwtExpiration() {
        return jwtExpiration;
    }

    public JWTGenerator(JwtProperties props) {
        this.key = Keys.hmacShaKeyFor(props.getSecret().getBytes(StandardCharsets.UTF_8));
        this.jwtExpiration = props.getExpiration();
        this.refreshExpiration = props.getRefreshExpiration();
    }

    public String generateToken(Authentication authentication) {
        String username = authentication.getName();
        return generateToken(username, jwtExpiration, "BEARER");
    }

    public String generateRefreshToken(Authentication authentication) {
        String username = authentication.getName();
        return generateToken(username, refreshExpiration, "REFRESH");
    }

    public String generateRefreshToken(String username) {
        return generateToken(username, refreshExpiration, "REFRESH");
    }

    public String generateToken(String username) {
        return generateToken(username, jwtExpiration, "BEARER");
    }

    /**
     * Generate a token enriched with userId and org memberships.
     */
    public String generateEnrichedToken(String username, Long userId,
            List<UserPrincipal.OrgMembershipInfo> orgMemberships) {
        return generateEnrichedToken(username, userId, orgMemberships, jwtExpiration, "BEARER");
    }

    /**
     * Generate a refresh token enriched with userId and org memberships.
     */
    public String generateEnrichedRefreshToken(String username, Long userId,
            List<UserPrincipal.OrgMembershipInfo> orgMemberships) {
        return generateEnrichedToken(username, userId, orgMemberships, refreshExpiration, "REFRESH");
    }

    private String generateEnrichedToken(String username, Long userId,
            List<UserPrincipal.OrgMembershipInfo> orgMemberships,
            long expiration, String tokenType) {
        Date currentDate = new Date();
        Date expireDate = new Date(currentDate.getTime() + expiration);

        // Convert org memberships to a list of maps for JSON serialization
        List<Map<String, Object>> orgsPayload = Collections.emptyList();
        if (orgMemberships != null) {
            orgsPayload = orgMemberships.stream()
                    .map(m -> {
                        Map<String, Object> entry = new HashMap<>();
                        entry.put("orgId", m.getOrgId());
                        entry.put("orgRole", m.getOrgRole());
                        return entry;
                    })
                    .collect(Collectors.toList());
        }

        return Jwts.builder()
                .setSubject(username)
                .setIssuedAt(currentDate)
                .setExpiration(expireDate)
                .claim("token_type", tokenType)
                .claim("userId", userId)
                .claim("orgs", orgsPayload)
                .signWith(key)
                .compact();
    }

    private String generateToken(String username, long expiration, String tokenType) {
        Date currentDate = new Date();
        Date expireDate = new Date(currentDate.getTime() + expiration);

        return Jwts.builder()
                .setSubject(username)
                .setIssuedAt(currentDate)
                .setExpiration(expireDate)
                .claim("token_type", tokenType)
                .signWith(key)
                .compact();
    }

    public String getUsernameFromJWT(String token) {
        Claims claims = Jwts.parserBuilder()
                .setSigningKey(key)
                .build()
                .parseClaimsJws(token)
                .getBody();
        return claims.getSubject();
    }

    public Long getUserIdFromJWT(String token) {
        Claims claims = Jwts.parserBuilder()
                .setSigningKey(key)
                .build()
                .parseClaimsJws(token)
                .getBody();
        Object userId = claims.get("userId");
        if (userId instanceof Number) {
            return ((Number) userId).longValue();
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    public List<UserPrincipal.OrgMembershipInfo> getOrgMembershipsFromJWT(String token) {
        Claims claims = Jwts.parserBuilder()
                .setSigningKey(key)
                .build()
                .parseClaimsJws(token)
                .getBody();
        Object orgsObj = claims.get("orgs");
        if (orgsObj instanceof List) {
            List<Map<String, Object>> orgsList = (List<Map<String, Object>>) orgsObj;
            return orgsList.stream()
                    .map(m -> UserPrincipal.OrgMembershipInfo.builder()
                            .orgId(((Number) m.get("orgId")).longValue())
                            .orgRole((String) m.get("orgRole"))
                            .build())
                    .collect(Collectors.toList());
        }
        return Collections.emptyList();
    }

    public boolean validateToken(String token) {
        try {
            Jwts.parserBuilder()
                    .setSigningKey(key)
                    .build()
                    .parseClaimsJws(token);
            return true;
        } catch (io.jsonwebtoken.ExpiredJwtException ex) {
            throw new AuthenticationCredentialsNotFoundException("JWT expired", ex);
        } catch (io.jsonwebtoken.JwtException ex) {
            throw new AuthenticationCredentialsNotFoundException("Invalid JWT", ex);
        }
    }
}