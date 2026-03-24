package com.vmp.oms.utils.dto;

import lombok.Data;

@Data
public class InvitationUserInfoForOrderDataDto {
    private Long invite_id;
    private Long invitation_user_id;
    private InvitationUserInfoForOrderData data;
}
