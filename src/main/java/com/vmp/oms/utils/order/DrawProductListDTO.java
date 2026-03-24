package com.vmp.oms.utils.order;

import lombok.Data;

import java.util.List;

@Data
public class DrawProductListDTO {
    private String productImg;//商品图片
    private String productName;//商品名称
    private int salePrice;//抽奖价
    private int productPrice;//市场价
    private int productStock;//商品库存
    private int productId;//商品Id
    private List<String> codeList;//中奖号码
    private String orderOpenTime;//开奖时间
}
