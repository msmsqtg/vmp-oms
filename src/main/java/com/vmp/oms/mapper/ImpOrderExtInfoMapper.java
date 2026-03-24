package com.vmp.oms.mapper;

import com.vmp.oms.pojo.ImpOrderExtInfo;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ImpOrderExtInfoMapper {
    void add(ImpOrderExtInfo extInfo);
    ImpOrderExtInfo findOneByMainId(long orderId);
    ImpOrderExtInfo findOneByImpIdAndAgentId(long impId,String agentOpenid,int limit);
}
