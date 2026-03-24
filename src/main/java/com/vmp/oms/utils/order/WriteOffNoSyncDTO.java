package com.vmp.oms.utils.order;

import lombok.Data;

@Data
public class WriteOffNoSyncDTO {
    private String signNo;//核销码
    private String signUserPhone;
    private long impId;//拼团活动id
    private long orderId;//订单id
    private long userType;//1 团长 2 团员
    private long signStatus;//核销状态 1 待核销 2 已核销
}
