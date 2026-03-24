package com.vmp.oms.utils;

public class ImpConstants {
    // 活动状态
    public static final int ACTIVITY_NOT_STARTED = 1;
    public static final int ACTIVITY_ONGOING = 2;
    public static final int ACTIVITY_ENDED = 4;
    public static final int ACTIVITY_PAUSED = 5;
    public static final int ACTIVITY_DELETED = 6;

    // 订单状态
    public static final int ORDER_DOING = 1;
    public static final int ORDER_FAIL = 2;
    public static final int ORDER_SUCCESS = 3;

    // 开关状态
    public static final int SWITCH_ON = 1;
    public static final int SWITCH_OFF = 2; // 注意：您的代码中似乎2是开启/限制？请根据实际数据库定义调整，这里假设遵循代码逻辑

    // 您的代码逻辑中：
    // multipleTimesSwitch: 2 = 限制 (仅限新用户/不可重复)
    // teamUpLimitSwitch: 2 = 限制名额
    // fuCardsSwitch: 2 = 开启集福
}
