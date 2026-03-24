package com.vmp.oms.utils;

public class OrderStatusUtil {

    /**
     * 判断订单状态
     * @param endTime 活动结束时间（时间戳）
     * @param expiredTime 订单结束时间（时间戳）
     * @param total 需要的人数
     * @param num 已有人数
     * @return 1-进行中，2-失败，3-成功
     */
    public static int getOrderStatus(long endTime, long expiredTime, int total, int num) {
        // 如果已有人数达到或超过需要人数，直接返回成功
        if (num >= total) {
            return 3;
        }

        long currentTime = System.currentTimeMillis();
        // 判断当前时间是否超过活动结束时间或订单结束时间
        if (currentTime >= endTime || currentTime >= expiredTime) {
            return 2;
        }

        // 否则返回进行中
        return 1;
    }
}
