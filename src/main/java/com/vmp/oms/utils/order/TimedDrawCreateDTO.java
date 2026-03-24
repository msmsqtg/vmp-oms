package com.vmp.oms.utils.order;

import lombok.Data;

@Data
public class TimedDrawCreateDTO extends OrderCreateDTO{
    private String code;//券码
    private String name;//姓名
    private String phone;//手机号
    private String agentCode;//代理人工号
}
