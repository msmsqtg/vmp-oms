package com.vmp.oms.service;

import com.alibaba.fastjson.JSONObject;

public interface BmsService {
    JSONObject indexInfo(long impId,long userId) throws Exception;
    JSONObject teamPurchaseProductInfo(long impId,long productId,long uid) throws Exception;
    JSONObject getConfigurationMain(long impId);
    JSONObject getConfigurationChild(long impId,long orderId);
    //校验活动状态
     void activityStatusCheck(long impId);
     void activityBlacklistCheck(long impId,long aUid);
     void activityTeamUpRepeatCheck(long impId,long aUid);
     void activityTeamUpLimitCheck(long impId);
     JSONObject indexBaseInfo(long impId) throws Exception;
}
