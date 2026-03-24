package com.vmp.oms.utils;

import com.alibaba.fastjson.JSONObject;
import org.apache.http.HttpException;
import org.apache.http.HttpResponse;
import org.apache.http.client.HttpClient;
import org.apache.http.client.entity.UrlEncodedFormEntity;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.client.methods.HttpPut;
import org.apache.http.client.utils.URIBuilder;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.HttpClientBuilder;
import org.apache.http.message.BasicNameValuePair;
import org.apache.http.util.EntityUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;

import javax.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.Charset;
import java.security.MessageDigest;
import java.util.*;

public class IntegralApi {

    @Autowired
    private Environment environment;

    private static Logger logger = LoggerFactory.getLogger(IntegralApi.class);

    public static boolean signVerify(String appSecret,HttpServletRequest request){
        Map<String, String[]> map=request.getParameterMap();
        Map<String, String> data=new HashMap<String, String>();
        for(String key:map.keySet()){
            data.put(key, map.get(key)[0]);
        }
        return signVerify(appSecret, data);
    }
    public static boolean signVerify(String appSecret,Map<String, String> params){
        Map<String, String> map=new HashMap<String, String>();
        for(String key:params.keySet()){
            if(!key.equals("sign")){
                map.put(key, params.get(key));
            }
        }
        String sign=sign(appSecret,map);
        if(sign.equals(params.get("sign"))){
            return true;
        }
        return false;
    }
    private static String toHexValue(byte[] messageDigest) {
        if (messageDigest == null)
            return "";
        StringBuilder hexValue = new StringBuilder();
        for (byte aMessageDigest : messageDigest) {
            int val = 0xFF & aMessageDigest;
            if (val < 16) {
                hexValue.append("0");
            }
            hexValue.append(Integer.toHexString(val));
        }
        return hexValue.toString();
    }
    /**
     * 生成验签
     * @param params
     * @return
     */
    public static String sign(String appSecret,Map<String,String> params){
        List<String> keys=new ArrayList<String>(params.keySet());
        keys.add("app_secret");
        Collections.sort(keys);
        String string="";
        for(String s:keys){
            if(s=="app_secret"){
                string+=appSecret;
            }else{
                string+=params.get(s);
            }
        }
        String sign="";
        try {
            sign = toHexValue(encryptMD5(string.getBytes(Charset.forName("utf-8"))));
        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("md5 error");
        }
        return sign;
    }
    private static byte[] encryptMD5(byte[] data)throws Exception{
        MessageDigest md5 = MessageDigest.getInstance("MD5");
        md5.update(data);
        return md5.digest();
    }
    public static void main(String[] args) {
        String appKey="app_key_test";
        String appSecret="app_secret_test";
        Map<String, String> params=new HashMap<String, String>();
        params.put("app_key", appKey);
        params.put("uid", "12");
        params.put("timestamp", "123456789");
        String sign=sign(appSecret,params);
        params.put("sign", sign);
        System.out.println(params);
        System.out.println(signVerify(appSecret, params));
    }

    public static String integralApi(String host,JSONObject param) throws IOException {
        HttpClient httpClient = HttpClientBuilder.create().build();
        String url = host;
        HttpPost httpPost = new HttpPost(url);
        // 设置请求的header
        httpPost.addHeader("Content-Type", "application/json;charset=utf-8");
        StringEntity entity = new StringEntity(param.toString(), "utf-8");
        entity.setContentEncoding("UTF-8");
        entity.setContentType("application/json");
        httpPost.setEntity(entity);
        // 执行请求
        HttpResponse response = httpClient.execute(httpPost);
        String res = EntityUtils.toString(response.getEntity(), "utf-8");
        return res;
    }

    public static String integralApi(String host,JSONObject param,String uri) throws IOException {
        HttpClient httpClient = HttpClientBuilder.create().build();
        String url = host + uri;
        // 设置请求的header
        HttpPost httpPost = new HttpPost(url);
        httpPost.addHeader("Content-Type", "application/json;charset=utf-8");
        StringEntity entity = new StringEntity(param.toString(), "utf-8");
        entity.setContentEncoding("UTF-8");
        entity.setContentType("application/json");
        httpPost.setEntity(entity);
        // 执行请求
        HttpResponse response = httpClient.execute(httpPost);
        String res = EntityUtils.toString(response.getEntity(), "utf-8");
        return res;
    }

    public static String integralApi(String host,JSONObject param,String uri,String rq) throws IOException {
        HttpClient httpClient = HttpClientBuilder.create().build();
        String url = host + uri;
        // 设置请求的header
        HttpPost httpPost = new HttpPost(url);
        httpPost.addHeader("Content-Type", "application/json;charset=utf-8");
        httpPost.addHeader("Rq", rq);
        StringEntity entity = new StringEntity(param.toString(), "utf-8");
        entity.setContentEncoding("UTF-8");
        entity.setContentType("application/json");
        httpPost.setEntity(entity);
        // 执行请求
        HttpResponse response = httpClient.execute(httpPost);
        String res = EntityUtils.toString(response.getEntity(), "utf-8");
        return res;
    }

    public static String integralApi(String url,String method,JSONObject param) throws IOException, HttpException, URISyntaxException {
        HttpClient httpClient = HttpClientBuilder.create().build();
        String res = "";
        long beginTime = System.currentTimeMillis();
        switch (method) {
            case "POST":
                HttpPost httpPost = new HttpPost(url);
                List formParams = new ArrayList();
                for (String key : param.keySet()) {
                    formParams.add(new BasicNameValuePair(key,param.get(key).toString()));
                }
                UrlEncodedFormEntity entity = new UrlEncodedFormEntity(formParams, "utf-8");
                entity.setContentEncoding("UTF-8");
                httpPost.setEntity(entity);
                // 执行请求
                HttpResponse response = httpClient.execute(httpPost);
                res = EntityUtils.toString(response.getEntity(), "utf-8");
                break;
            case "PUT":
                HttpPut httpPut = new HttpPut(url);
                List formParam = new ArrayList();
                for (String key : param.keySet()) {
                    formParam.add(new BasicNameValuePair(key,param.get(key).toString()));
                }
                UrlEncodedFormEntity entities = new UrlEncodedFormEntity(formParam, "utf-8");
                entities.setContentEncoding("UTF-8");
                httpPut.setEntity(entities);
                // 执行请求
                HttpResponse resp = httpClient.execute(httpPut);
                res = EntityUtils.toString(resp.getEntity(), "utf-8");
                break;
            case "GET":
                URIBuilder builder = new URIBuilder(url);
                for (String key : param.keySet()) {
                    builder.setParameter(key,param.get(key).toString());
                }
                // 构建带有参数的URI
                URI uri = builder.build();
                HttpGet httpGet = new HttpGet(uri);
                // 发送请求
                HttpResponse httpResponse = httpClient.execute(httpGet);
                res = EntityUtils.toString(httpResponse.getEntity(), "utf-8");
                break;
            default:
        }
        logger.info("调用时间:"+(System.currentTimeMillis()-beginTime)/1000+"响应报文:"+res+":url="+url);
        return res;
    }
}
