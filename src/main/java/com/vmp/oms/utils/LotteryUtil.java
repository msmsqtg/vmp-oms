package com.vmp.oms.utils;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

public class LotteryUtil {
    /**
     * 根据商品库存数进行随机抽奖。
     *
     * @param itemStocks 一个 Map，键为商品标识 (例如，商品名称或 ID)，值为该商品的当前库存数量。
     * @return 中奖的商品标识；如果没有任何库存，则返回 null。
     */
    public static Integer getRandomItemByStock(Map<Integer, Integer> itemStocks) {
        if (itemStocks == null || itemStocks.isEmpty()) {
            return null;
        }

        // 计算总库存数
        int totalStock = 0;
        for (int stock : itemStocks.values()) {
            totalStock += Math.max(0, stock); // 确保库存不为负数
        }

        if (totalStock <= 0) {
            return null; // 没有可抽奖的商品
        }

        // 生成一个 0 到 (总库存数 - 1) 的随机数
        Random random = new Random();
        int randomNumber = random.nextInt(totalStock);

        // 遍历商品库存，确定哪个商品被抽中
        int currentStockSum = 0;
        for (Map.Entry<Integer, Integer> entry : itemStocks.entrySet()) {
            int stock = Math.max(0, entry.getValue());
            currentStockSum += stock;
            if (randomNumber < currentStockSum) {
                return entry.getKey(); // 返回中奖的商品标识
            }
        }

        // 这段代码理论上不应该执行到，除非 totalStock 的计算有误
        return null;
    }

    public static void main(String[] args) {
        // 示例商品库存
        Map<Integer, Integer> stocks = new HashMap<>();
        stocks.put(1, 10);
        stocks.put(2, 5);
        stocks.put(3, 20);
        stocks.put(4, 0); // 库存为 0 的商品不参与抽奖

        // 进行多次抽奖以观察概率分布
        Map<Integer, Integer> results = new HashMap<>();
        int numDraws = 10000;
        for (int i = 0; i < numDraws; i++) {
            Integer winner = getRandomItemByStock(stocks);
            if (winner != null) {
                results.put(winner, results.getOrDefault(winner, 0) + 1);
            }
        }

        System.out.println("进行了 " + numDraws + " 次抽奖，结果如下：");
        for (Map.Entry<Integer, Integer> entry : results.entrySet()) {
            System.out.println(entry.getKey() + ": " + entry.getValue() + " 次 (" +
                    String.format("%.2f%%", (double) entry.getValue() / numDraws * 100) + ")");
        }
    }
}
