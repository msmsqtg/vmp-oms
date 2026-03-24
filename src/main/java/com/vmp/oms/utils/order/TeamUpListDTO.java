package com.vmp.oms.utils.order;

import com.alibaba.fastjson.JSONArray;
import lombok.Data;

@Data
public class TeamUpListDTO {
    private long childId;
    private String orderNo;
    private String orderExpirationTime;
    private long orderExpirationTimeInt;
    private int num;//需再邀请多人人的数量
    private JSONArray photos;
    private int totalNum;//总共需求多少人
    private int status;//1进行中 2 失败 3 成功
    private String activityEndTime;
    //商品图片名称
    private String productImg;
    private String productName;
    private String failRemark;//失败原因
    //productId、orderId
    private long productId;
    private long orderId;
    //定时抽奖
    private String code;//券码
    private String openTime;//开奖日期
    private long orderProductId;//订单商品表主键
}
