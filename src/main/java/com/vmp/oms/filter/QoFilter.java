package com.vmp.oms.filter;

public class QoFilter {
    public Boolean checkIdsForSql(String r){
        //除了数字和英文逗号不能有其他任何东西
        String pattern = "[\\d,]+";
        boolean isMatch = r.matches(pattern);
        System.out.println(r+"有其他字符result="+isMatch);
        return isMatch;
    }
}
