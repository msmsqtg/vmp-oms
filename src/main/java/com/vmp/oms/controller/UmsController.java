package com.vmp.oms.controller;

import com.alibaba.fastjson.JSONObject;
import com.vmp.oms.service.OmsService;
import com.vmp.oms.service.UmsService;
import com.vmp.oms.utils.ResultInfoDTO;
import com.vmp.oms.utils.StringUtils;
import com.vmp.oms.utils.order.WriteOffReqDTO;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

@Api(tags = "用户系统,ums")
@RestController
public class UmsController {
    private final UmsService umsService;
    private final OmsService omsService;

    public UmsController(UmsService umsService, OmsService omsService) {
        this.umsService = umsService;
        this.omsService = omsService;
    }

    @ApiOperation("获取分享人信息")
    @CrossOrigin(origins = {"*"})
    @RequestMapping(method = RequestMethod.GET,value = {"/team/up/share/user/info"})
    public ResultInfoDTO teamUpOrderInfo(@RequestHeader("user-id") String userId, @RequestParam("shareUserId") long shareUserId){
        ResultInfoDTO resultDTO = new ResultInfoDTO();
        resultDTO.setCode("00000");
        resultDTO.setMsg("操作成功");
        try{
            //查用户数据
            long aUid = Long.parseLong(userId);
            JSONObject object = umsService.shareUserInfo(aUid,shareUserId);
            resultDTO.setData(object);
        }catch (IllegalArgumentException e){
            resultDTO.setCode("B0001");
            resultDTO.setMsg(e.getMessage());
        }
        return resultDTO;
    }

    @ApiOperation("用户奖品核销接口")
    @CrossOrigin(origins = {"*"})
    @RequestMapping(method = RequestMethod.POST,value = {"/user/order/write/off"})
    public ResultInfoDTO orderWriteOff(@RequestHeader("user-id") String userId, @RequestBody Optional<WriteOffReqDTO> writeOffInfo){
        ResultInfoDTO resultDTO = new ResultInfoDTO();
        resultDTO.setCode("00000");
        resultDTO.setMsg("操作成功");
        try{
            long orderId = 0;
            String requestNo = "";
           WriteOffReqDTO req = writeOffInfo.get();
           if(req.getOrderId()!=null){
               orderId = req.getOrderId();
           } else {
               throw new RuntimeException("orderId 缺失");
           }
            if(!StringUtils.isNullOrBlank(req.getRequestNo())){
                requestNo = req.getRequestNo();
            } else {
                throw new RuntimeException("requestNo 缺失");
            }
            //查用户数据
            long aUid = Long.parseLong(userId);
            JSONObject object = omsService.userOrderWriteOff(aUid,orderId,requestNo);
            if(!object.getString("code").equals("00000")){
                throw new RuntimeException(object.getString("msg"));
            }
            resultDTO.setData(object);
        }catch (IllegalArgumentException e){
            resultDTO.setCode("B0001");
            resultDTO.setMsg(e.getMessage());
        }catch (Exception e){
            resultDTO.setCode("B0002");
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
