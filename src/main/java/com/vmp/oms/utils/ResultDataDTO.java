package com.vmp.oms.utils;

import com.alibaba.fastjson.JSONArray;
import lombok.Data;

@Data
public class ResultDataDTO {
    private String code;
    private String msg;
    private Integer total;
    private Integer pages;
    private Integer pageSize;
    private Integer pageNum;
    private JSONArray data;
}
