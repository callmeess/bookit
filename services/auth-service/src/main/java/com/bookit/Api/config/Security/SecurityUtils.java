package com.bookit.Api.config.Security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import com.bookit.Api.domain.User;
import com.bookit.Api.infra.repository.UserRepository;

/**
 * Utility class to retrieve the currently authenticated user.
 * Now aware of {@link UserPrincipal} — can return userId without a DB hit.
 */
@Component
public class SecurityUtils {

    private static UserRepository userRepository;

    @Autowired
    public SecurityUtils(UserRepository userRepository) {
        SecurityUtils.userRepository = userRepository;
    }

    /**
     * Get the {@link UserPrincipal} from the security context, or null.
     */
    public static UserPrincipal getCurrentPrincipal() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        Object principal = authentication.getPrincipal();
        if (principal instanceof UserPrincipal) {
            return (UserPrincipal) principal;
        }
        return null;
    }

    /**
     * Get the current user's ID without a DB query (from UserPrincipal).
     */
    public static Long getCurrentUserId() {
        UserPrincipal principal = getCurrentPrincipal();
        if (principal != null) {
            return principal.getUserId();
        }

        // Legacy fallback: if there's no UserPrincipal, try to resolve the UserDetails
        // principal through the userRepository to obtain the user id.
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }

        Object p = authentication.getPrincipal();
        if (p instanceof UserDetails) {
            String username = ((UserDetails) p).getUsername();
            return userRepository.findByUsername(username).map(User::getUserId).orElse(null);
        }

        return null;
    }

    /**
     * Get the currently authenticated user entity from the database.
     * Prefer {@link #getCurrentUserId()} or {@link #getCurrentPrincipal()} when
     * possible.
     */
    public static User getCurrentUser() {
        // Fast path: use UserPrincipal
        UserPrincipal principal = getCurrentPrincipal();
        if (principal != null) {
            return userRepository.findById(principal.getUserId()).orElse(null);
        }

        // Legacy fallback
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }

        Object p = authentication.getPrincipal();

        if (p instanceof UserDetails) {
            String username = ((UserDetails) p).getUsername();
            return userRepository.findByUsername(username).orElse(null);
        }

        return null;
    }

    /**
     * Get the username of the currently authenticated user.
     */
    public static String getCurrentUsername() {
        UserPrincipal principal = getCurrentPrincipal();
        if (principal != null) {
            return principal.getUsername();
        }

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        Object p = authentication.getPrincipal();
        if (p instanceof UserDetails) {
            return ((UserDetails) p).getUsername();
        }
        return null;
    }
}
