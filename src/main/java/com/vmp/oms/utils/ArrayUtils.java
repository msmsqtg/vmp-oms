package com.vmp.oms.utils;

import java.util.Arrays;

public class ArrayUtils {
    public static boolean contains(int target, int[] array) {
        if (array == null || array.length == 0) {
            return false;
        }
        return Arrays.stream(array).anyMatch(element -> element == target);
    }
}
