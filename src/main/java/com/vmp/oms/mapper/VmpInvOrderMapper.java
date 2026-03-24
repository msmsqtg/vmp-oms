package com.vmp.oms.mapper;

import com.vmp.oms.pojo.VmpInvOrder;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface VmpInvOrderMapper {
    void save(VmpInvOrder vmpInvOrder);
}
