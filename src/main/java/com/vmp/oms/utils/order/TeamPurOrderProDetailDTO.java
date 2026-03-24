package com.vmp.oms.utils.order;

import lombok.Data;

import java.util.List;

@Data
public class TeamPurOrderProDetailDTO {
    private long id;
    private String productName;
    private String productImg;
    private String orderNo;
    private long num;//商品数量
    private String createTime;
    private String agentName;//代理人姓名
    private String agentPhone;//代理人手机号
    private int writeOffStatus;//1 待核销 2 已核销 3 无需核销
    private String writeOffTime;
    private String writeOffUrl;//核销链接
    private long qty;

    //定时抽奖
    private String deliveryTime;//中奖时间
    private int productPrice;//市场价
    private int salePrice;//抽奖价

    //健步走
    private long writeOffExpiryTime;//拜访签到二维码失效时间
    private int writeOffType;//核销类型 1 到会核销 2 拜访签到
}
