package com.vmp.oms.utils.order;

import lombok.Data;

@Data
public class CardNotifyDataDTO {
    private String orderNo;//供应链订单编号,去查看用
    private Integer state;//状态 1 成功 其他失败
    private String transactionCode;//活动订单编号,记录供应链订单编号用
    private String msg;//提示信息
}
