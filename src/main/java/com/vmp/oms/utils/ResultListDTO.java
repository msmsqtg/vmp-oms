package com.vmp.oms.utils;

import com.alibaba.fastjson.JSONArray;
import lombok.Data;

@Data
public class ResultListDTO {
    private String code;
    private String msg;
    private int pageNum;
    private int pageSize;
    private int total;
    private int pages;
    private JSONArray data;
}
