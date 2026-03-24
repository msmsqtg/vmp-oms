package com.vmp.oms.service.impl;

import com.alibaba.fastjson.JSONObject;
import com.vmp.oms.service.BmsService;
import com.vmp.oms.utils.h5.IndexReqDTO;
import org.springframework.beans.factory.annotation.Autowired;

public abstract class AbstractIndexProcessor<T extends IndexReqDTO> {
    @Autowired
    BmsService bmsService;
    // 模板方法（final防止覆盖流程） 抽象方法子类可以实现
    public final JSONObject execute(long uid, T info) throws Exception {
        JSONObject object = new JSONObject();
        if(indexSwitch()){
            object = indexBaseInfo(info.getImpId());
            //数据维护
            object = indexContent(uid,info,object);
        }
        return object;
    }
    // 钩子方法：可选覆盖
    protected boolean indexSwitch() {//默认是拼团
        return true;
    }
    protected JSONObject indexBaseInfo(long impId) throws Exception {
        JSONObject object;
        try{
            object = bmsService.indexBaseInfo(impId);
        }catch (Exception e){
            throw new Exception(e.getMessage());
        }
        return object;
    }
    protected abstract JSONObject indexContent(long uid, T info,JSONObject object) throws Exception;
}
