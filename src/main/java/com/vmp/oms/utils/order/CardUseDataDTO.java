package com.vmp.oms.utils.order;

import lombok.Data;

import java.util.List;

@Data
public class CardUseDataDTO {
    private String activityId;
    private String productSpuId;
    private Integer pWay;//不传默认 0 单次履约 1 批量履约
    private Integer quantity;//购买数量
    private String shopOrderNo;//活动订单号
    private String userId;//活动用户id
    private Integer transactionType;//交易类型
    private List<CardUseDataVoucherDTO> vouchers;//批量履约卡号信息
}
