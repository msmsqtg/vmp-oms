package com.vmp.oms.utils.vo;

import lombok.Data;

@Data
public class InvitationUserInfoForOrderVo {
    private String name;//姓名
    private String phone_no;//手机号
    private String verification_code;//验证码
    private String id_card_no;//身份证号
    private String numeric_word;//数字编码
    private String string_word;//字符串
    private String organization_name;//机构名称
    private int draw_num;//抽奖次数
    private int gender;//性别
    private long invite_id;//邀请码id
    private long invitation_user_id;//邀请码用户id
}
