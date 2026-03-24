package com.vmp.oms.mapper;

import com.vmp.oms.pojo.ImpOrderWhitelistInfo;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface ImpOrderWhitelistInfoMapper {
    void add(ImpOrderWhitelistInfo whitelistInfo);
    void update(ImpOrderWhitelistInfo whitelistInfo);
    List<ImpOrderWhitelistInfo> findOrderListByImpIdAndWhitelistId(long impId,long whitelistId);
}
