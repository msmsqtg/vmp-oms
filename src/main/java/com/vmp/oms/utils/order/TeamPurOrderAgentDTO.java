package com.vmp.oms.utils.order;

import lombok.Data;

@Data
public class TeamPurOrderAgentDTO {
    private long id;
    private String productName;
    private String productImg;
    private String orderNo;
    private String createTime;
    private int writeOffStatus;//1 待核销 2 已核销 3 无需核销
    private String writeOffTime;
    private String writeOffUrl;//核销链接
    private String name;//姓名
    private String phone;//手机号
    //健步走新增分享人信息,团员才有
    private String shareUserName;//分享人姓名
    private String shareUserPhone;//分享人手机号
    private int writeOffType;//核销类型 1 到会 2 拜访签到
    private int writeOffExpiryTime;//本次核销过期时间
    private String requestNo;//用户核销请求号
}
