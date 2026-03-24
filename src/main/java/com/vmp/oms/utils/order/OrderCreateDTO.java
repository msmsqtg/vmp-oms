package com.vmp.oms.utils.order;

import lombok.Data;

@Data
public class OrderCreateDTO {
    private long impId;//活动id,查活动配置用
    private long agentActivityId;//邀约活动id
    private long agentId;//代理人id
}
