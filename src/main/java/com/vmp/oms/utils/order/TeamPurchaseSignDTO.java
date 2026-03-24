package com.vmp.oms.utils.order;

import lombok.Data;

@Data
public class TeamPurchaseSignDTO {
    private long inviteId;//邀约活动id
    private long relaActivityId;//拼团活动id
    private long relaActivityOrderId;//拼团订单号
    private long  relaActivityType;//活动类型 1 盲盒 2 拼团
    private long rewardLevelId;//奖项等级id
    private String rewardLevelName;//奖品等级名称
    private String rewardProductName;//奖品名称
    private String saleName;//业务员名称
    private String saleOrg;//业务员机构信息
    private long userId;
    private String salePhone;//业务员手机号
    private String userPhone;//用户手机号
    private String userName;//客户姓名
    private long userType;//用户类型 1 团长 2 团员 默认 1
}
