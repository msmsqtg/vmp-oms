package com.vmp.oms.utils.dto;

import lombok.Data;

@Data
public class InvitationUserInfoForOrderData {
    private String name;//姓名
    private String phone_no;//手机号
    private String verification_code;//验证码
    private String id_card_no;//身份证号
    private String numeric_word;//数字编码
    private String string_word;//字符串
    private String organization_name;//机构名称
    private int lottery_count;//抽奖次数
    private int gender;//性别
    private String region;//区域
    private String image_text;//图片区域
}
