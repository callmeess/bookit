package com.bookit.Api.config.Security;

import java.util.Collection;
import java.util.Collections;
import java.util.List;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

/**
 * Custom authentication principal carrying userId and organization memberships.
 * Replaces the default Spring Security {@code User} so that downstream code
 * (SecurityUtils, AccessControlService) can resolve the user without an extra
 * DB hit.
 */
@Getter
@Builder
@AllArgsConstructor
public class UserPrincipal implements UserDetails {

    private final Long userId;
    private final String username;
    private final String password;
    private final boolean active;
    private final List<OrgMembershipInfo> orgMemberships;

    // ── UserDetails contract ──────────────────────────────────

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        // Return a generic "ROLE_USER" authority; fine-grained permissions
        // are checked via AccessControlService, not Spring authorities.
        return Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER"));
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return active;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return active;
    }

    // ── Org membership helpers ─────────────────────────────────

    /**
     * Check if the user is a member of the given organization.
     */
    public boolean isMemberOfOrg(Long orgId) {
        return orgMemberships != null &&
                orgMemberships.stream().anyMatch(m -> m.getOrgId().equals(orgId));
    }

    /**
     * Check if the user is an OWNER or ADMIN of the given organization.
     */
    public boolean isOrgAdminOrOwner(Long orgId) {
        return orgMemberships != null &&
                orgMemberships.stream().anyMatch(m -> m.getOrgId().equals(orgId) &&
                        ("OWNER".equals(m.getOrgRole()) || "ADMIN".equals(m.getOrgRole())));
    }

    // ── Inner DTO ──────────────────────────────────────────────

    @Getter
    @Builder
    @AllArgsConstructor
    public static class OrgMembershipInfo {
        private final Long orgId;
        private final String orgName;
        private final String orgRole; // OWNER, ADMIN, MEMBER
    }
}
