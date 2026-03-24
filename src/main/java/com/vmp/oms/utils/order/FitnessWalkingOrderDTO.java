package com.vmp.oms.utils.order;

import lombok.Data;

@Data
public class FitnessWalkingOrderDTO extends OrderCreateDTO{
    private Integer productId;//可选商品有多个，选择一个
}
