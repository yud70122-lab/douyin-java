package com.douyin.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserSyncVO {

    private Object tags;
    private Object history;
    private Object collect;
    private Object cart;
    private Object order;
    private String version;
    private Boolean hasMore;
}
