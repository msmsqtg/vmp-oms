package com.vmp.oms.utils.order;

import lombok.Data;

@Data
public class TeamUpCreateDTO extends OrderCreateDTO {
    private int accessPoint;//入口类型 1 扫码（扫代理人二维码）; 2 分享链接（活动链接）
    private long shareUserId;//分享人id 入口类型为1 不需要 2 必须有
    private long agentId;//代理人id,入口类型是1时必填，获取工号、姓名、手机号和机构用
    private long impId;//活动id,查活动配置用
    private long agentActivityId;//邀约活动id
    private long orderId;//组团活动id
    //private long activityUserId;//活动用户id,请求头中带
    private String name;//拼团时如果模式是白名单且白名单类型是姓名加身份证
    private String idCardNo;
    private long productId;//拼团获取开团需要指定开团商品

    //定时抽奖
    private String agentCode;//代理人工号
    private String code;//券码
    private String phone;//手机号
}
