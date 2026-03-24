package com.vmp.oms.utils;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;

import java.util.List;

public class JsonUtils {
    /**
     * 将 POJO 类实例转换为 Fastjson JSONObject
     *
     * @param object POJO 类实例
     * @return Fastjson JSONObject
     */
    public static JSONObject toJsonObject(Object object) {
        if (object == null) {
            return null;
        }
        return (JSONObject) JSON.toJSON(object);
    }
    public static JSONArray listToJsonArray(List<?> list) {
        if (list == null || list.isEmpty()) {
            return new JSONArray(); // 返回空 JSONArray
        }

        JSONArray jsonArray = new JSONArray();
        for (Object obj : list) {
            //Fastjson可以自动将java对象转换为jsonobject，如果list里面的对象是基本类型，那么也可以正确的处理。
            JSONObject jsonObject = (JSONObject) JSONObject.toJSON(obj);
            jsonArray.add(jsonObject);
        }

        return jsonArray;
    }

}
