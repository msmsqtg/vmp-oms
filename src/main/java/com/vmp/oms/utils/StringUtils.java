package com.vmp.oms.utils;

import com.google.protobuf.Message;
import com.google.protobuf.util.JsonFormat;
import org.springframework.stereotype.Service;

@Service
public class StringUtils {
    public String getReplacedString(String obj,String target){
        return obj.replace(String.valueOf(target),"");
    }
    public static String message2json(Message builder){
        try {
            return JsonFormat.printer().print(builder).replaceAll("\n","");
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }
        return null;
    }
    /**
     * 对中文加字母数字的名字进行脱敏处理，最后一个字替换为星号。
     *
     * @param name 原始名字
     * @return 脱敏后的名字
     */
    public static String maskLastName(String name) {
        if (name == null || name.isEmpty()) {
            return name; // 如果名字为空或null，直接返回
        }

        int length = name.length();
        if (length <= 1) {
            return "*"; // 如果名字只有一个字符，直接返回星号
        }

        return name.substring(0, length - 1) + "*"; // 截取除了最后一个字符的部分，加上星号
    }
    public static boolean isNullOrBlank(String str) {
        return org.apache.commons.lang3.StringUtils.isBlank(str);
    }

    /**
     * 将 11 位手机号码的中间四位脱敏
     *
     * @param phoneNumber 手机号码
     * @return 脱敏后的手机号码，如果手机号码格式不正确，则返回原手机号码
     */
    public static String maskPhoneNumber(String phoneNumber) {
        if (phoneNumber == null || phoneNumber.length() != 11) {
            return phoneNumber; // 如果手机号码为空或长度不为 11，则返回原手机号码
        }

        return phoneNumber.substring(0, 3) + "****" + phoneNumber.substring(7);
    }
}
