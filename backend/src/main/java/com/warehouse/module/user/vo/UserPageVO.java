package com.warehouse.module.user.vo;

import lombok.Data;

import java.util.List;

@Data
public class UserPageVO {
    private List<UserVO> records;
    private long total;
    private long current;
    private long size;
}
