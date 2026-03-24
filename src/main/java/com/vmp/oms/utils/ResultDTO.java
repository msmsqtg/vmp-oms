package com.vmp.oms.utils;


import com.alibaba.fastjson.JSONArray;

public class ResultDTO {
    private String code;
    private String msg;
    private JSONArray data;

    private Integer count;

    private Integer totalCount;

    public String getCode() {
        return code;
    }

    public String getMsg() {
        return msg;
    }

    public JSONArray getData() {
        return data;
    }

    public Integer getCount() {
        return count;
    }

    public Integer getTotalCount() {
        return totalCount;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public void setMsg(String msg) {
        this.msg = msg;
    }

    public void setData(JSONArray data) {
        this.data = data;
    }

    public void setCount(Integer count) {
        this.count = count;
    }

    public void setTotalCount(Integer totalCount) {
        this.totalCount = totalCount;
    }
}
