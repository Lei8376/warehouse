package com.warehouse.security;

import com.warehouse.module.user.entity.SysUser;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;

public enum CompanyModule {
    SHIPPING(1), FINANCE(2), PERSONNEL(4);

    private final int bit;

    CompanyModule(int bit) {
        this.bit = bit;
    }

    public String authority() {
        return "MODULE_" + name();
    }

    public static int mask(Collection<CompanyModule> modules) {
        return modules == null ? 0 : modules.stream().mapToInt(module -> module.bit).reduce(0, (a, b) -> a | b);
    }

    public static List<CompanyModule> assignedTo(SysUser user) {
        if ("ADMIN".equals(user.getRole())) return List.of(values());
        if (!"COMPANY_STAFF".equals(user.getRole()) || user.getModulePermissions() == null) return List.of();
        return Arrays.stream(values()).filter(module -> (user.getModulePermissions() & module.bit) != 0).toList();
    }

    public static List<SimpleGrantedAuthority> authoritiesFor(SysUser user) {
        var authorities = new java.util.ArrayList<SimpleGrantedAuthority>();
        authorities.add(new SimpleGrantedAuthority("ROLE_" + user.getRole()));
        for (CompanyModule module : assignedTo(user)) {
            authorities.add(new SimpleGrantedAuthority(module.authority()));
        }
        return List.copyOf(authorities);
    }
}
