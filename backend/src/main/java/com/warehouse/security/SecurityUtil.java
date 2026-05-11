package com.warehouse.security;

import com.warehouse.common.ErrorCode;
import com.warehouse.common.BusinessException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public class SecurityUtil {

    public static Long getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return (Long) authentication.getPrincipal();
    }

    public static UserTokenDetails getCurrentUserDetails() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getDetails() == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return (UserTokenDetails) authentication.getDetails();
    }

    public static String getCurrentRole() {
        return getCurrentUserDetails().getRole();
    }

    public static boolean isAdmin() {
        return "ADMIN".equals(getCurrentRole());
    }

    public static boolean isAgent() {
        return "AGENT".equals(getCurrentRole());
    }

    public static boolean isUser() {
        return "USER".equals(getCurrentRole());
    }
}
