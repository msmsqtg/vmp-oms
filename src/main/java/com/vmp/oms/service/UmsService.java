package com.vmp.oms.service;

import com.alibaba.fastjson.JSONObject;

public interface UmsService {
    JSONObject shareUserInfo(long aUid,long shareUserId) throws IllegalArgumentException;
}
