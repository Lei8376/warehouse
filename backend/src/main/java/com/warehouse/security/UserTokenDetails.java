package com.warehouse.security;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class UserTokenDetails {
    private Long userId;
    private String username;
    private String role;
}
