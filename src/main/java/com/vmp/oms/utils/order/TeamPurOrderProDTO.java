package com.vmp.oms.utils.order;

import lombok.Data;

@Data
public class TeamPurOrderProDTO {
    private long id;
    private String productName;
    private String productImg;
    private String orderNo;
    private String createTime;
    private int writeOffStatus;//1 待核销 2 已核销 3 无需核销
    private String writeOffTime;
    private String writeOffUrl;//核销链接
    private long productId;
    private int productType;//商品类型 1 实物 2 虚拟
    private int exchangeStatus;//兑换状态(包含已过期) 1 未兑换 2 已兑换 3 已过期
    private String validityPeriodStart;
    private String validityPeriodEnd;
}
