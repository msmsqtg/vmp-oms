package com.vmp.oms.utils.order;

import lombok.Data;

@Data
public class CardUseDTO {
    private String activityName;//活动名称
    private String businessId;
    private String data;
    private String transactionCode;//卡券code
    private String jumpUrl;//跳转地址
    private String productDesc;
    private String userNotice;
    private String productName;
    private String productPic;
    private String requestId;
}
