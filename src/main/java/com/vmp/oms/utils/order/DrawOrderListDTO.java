package com.vmp.oms.utils.order;

import lombok.Data;

@Data
public class DrawOrderListDTO {
    private String productImg;
    private String productName;
    private Integer status;
    private String code;
    private String openTime;
    private Integer orderId;
}
