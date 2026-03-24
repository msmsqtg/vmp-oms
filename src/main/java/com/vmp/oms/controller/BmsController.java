package com.vmp.oms.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.imp.micro.service.admin.AdminGrpc;
import com.imp.micro.service.admin.AgentInfoDTO;
import com.imp.micro.service.admin.GetAgentInfoByIdReq;
import com.imp.micro.service.admin.GetAgentInfoByIdResp;
import com.vmp.oms.service.BmsService;
import com.vmp.oms.service.impl.h5.IndexRunServiceImpl;
import com.vmp.oms.utils.ResultInfoDTO;
import com.vmp.oms.utils.StringUtils;
import com.vmp.oms.utils.h5.IndexReqDTO;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import net.devh.boot.grpc.client.inject.GrpcClient;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

@Api(tags = "H5活动信息获取,h5-bms")
@RestController
public class BmsController {
    @GrpcClient("vmp-bms")
    AdminGrpc.AdminBlockingStub adminBlockingStub;
    @Resource
    BmsService bmsService;
    private final IndexRunServiceImpl indexRunService;

    public BmsController(IndexRunServiceImpl indexRunService) {
        this.indexRunService = indexRunService;
    }

    @ApiOperation("活动首页信息")
    @CrossOrigin(origins = {"*"})
    @RequestMapping(method = RequestMethod.GET,value = {"/bms/team/up/info"})
    public ResultInfoDTO teamUpMainUpdateStatus(@RequestParam("impId") Integer impId,@RequestHeader("user-id") String userId){
        ResultInfoDTO resultDTO = new ResultInfoDTO();
        resultDTO.setCode("00000");
        resultDTO.setMsg("操作成功");
        try{
            JSONObject object;
            JSONObject obj = bmsService.getConfigurationMain(impId);
            int type = obj.getJSONObject("main").getIntValue("type");
            long aUid = Long.parseLong(userId);
            if(type == 4){
                //健步走
                IndexReqDTO info = new IndexReqDTO();
                info.setUid(aUid);
                info.setImpId(impId);
                object = indexRunService.execute(aUid,info);
                if(!object.getString("code").equals("00000")){
                    throw new RuntimeException(object.getString("msg"));
                }
                object.remove("code");
                object.remove("msg");
            } else {
                object = bmsService.indexInfo(impId,aUid);
            }
            resultDTO.setData(object);
        }catch (RuntimeException e){
            resultDTO.setCode("A0003");
            resultDTO.setMsg(e.getMessage());
        }catch (Exception e){
            resultDTO.setCode("B0001");
            resultDTO.setMsg(e.getMessage());
        }
        return resultDTO;
    }

    @ApiOperation("拼团活动商品详情页数据")
    @CrossOrigin(origins = {"*"})
    @RequestMapping(method = RequestMethod.GET,value = {"/bms/team/purchase/product/info"})
    public ResultInfoDTO teamUpMainUpdateStatus(@RequestParam("impId") Integer impId,@RequestParam("productId") Integer productId,@RequestHeader("user-id") String userId){
        ResultInfoDTO resultDTO = new ResultInfoDTO();
        resultDTO.setCode("00000");
        resultDTO.setMsg("操作成功");
        try{
            long aUid = Long.parseLong(userId);
            JSONObject object = bmsService.teamPurchaseProductInfo(impId,productId,aUid);
            resultDTO.setData(object);
        }catch (RuntimeException e){
            resultDTO.setCode("A0003");
            resultDTO.setMsg(e.getMessage());
        }catch (Exception e){
            resultDTO.setCode("B0001");
            resultDTO.setMsg(e.getMessage());
        }
        return resultDTO;
    }

    @ApiOperation("拼团活动首页信息")
    @CrossOrigin(origins = {"*"})
    @RequestMapping(method = RequestMethod.GET,value = {"/bms/team/purchase/info"})
    public ResultInfoDTO teamPurchaseMainUpdateStatus(@RequestParam("impId") Integer impId,@RequestHeader("user-id") String userId){
        ResultInfoDTO resultDTO = new ResultInfoDTO();
        resultDTO.setCode("00000");
        resultDTO.setMsg("操作成功");
        try{
            long aUid = Long.parseLong(userId);
            JSONObject object = bmsService.indexInfo(impId,aUid);
            resultDTO.setData(object);
        }catch (RuntimeException e){
            resultDTO.setCode("A0003");
            resultDTO.setMsg(e.getMessage());
        }catch (Exception e){
            resultDTO.setCode("B0001");
            resultDTO.setMsg(e.getMessage());
        }
        return resultDTO;
    }

    @ApiOperation("代理人信息")
    @CrossOrigin(origins = {"*"})
    @RequestMapping(method = RequestMethod.GET,value = {"/bms/team/up/agent/info"})
    public ResultInfoDTO teamUpMainUpdateStatus(@RequestParam("agentId") long agentId,@RequestParam("agentActivityId") long agentActivityId){
        ResultInfoDTO resultDTO = new ResultInfoDTO();
        resultDTO.setCode("00000");
        resultDTO.setMsg("操作成功");
        try{
            GetAgentInfoByIdReq.Builder req = GetAgentInfoByIdReq.newBuilder();
            req.setAgentActivityId(agentActivityId);
            req.setAgentId(agentId);
            GetAgentInfoByIdResp.Builder res = adminBlockingStub.getAgentInfoById(req.build()).toBuilder();
            if(res.getCode()!=0){
                throw new Exception(res.getMsg());
            }
            JSONObject object = new JSONObject();
            AgentInfoDTO.Builder aInfo = res.getData().toBuilder();
            String ai = StringUtils.message2json(aInfo.build());
            JSONObject aiObj = JSON.parseObject(ai);
            object.put("data",aiObj);
            resultDTO.setData(object);
        }catch (Exception e){
            resultDTO.setCode("B0001");
            resultDTO.setMsg(e.getMessage());
        }
        return resultDTO;
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResultInfoDTO handleMissingServletRequestParameterException(MissingServletRequestParameterException ex) {
        String parameterName = ex.getParameterName();
        String parameterType = ex.getParameterType();
        String errorMessage = String.format("必填参数:'%s'缺失,类型:%s.", parameterName, parameterType);
        //这里可以添加日志记录。
        ResultInfoDTO resultDTO = new ResultInfoDTO();
        resultDTO.setCode("B0001");
        resultDTO.setMsg(ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorMessage).getBody());
        return resultDTO;
    }
}
