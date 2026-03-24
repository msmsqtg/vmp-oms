package com.vmp.oms.service.impl.mq;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vmp.oms.config.RabbitMQConfig;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;

@Service
public class MessageProducer {

    @Autowired(required = false)
    private RabbitTemplate rabbitTemplate;

    @Autowired(required = false)
    private ObjectMapper objectMapper; // 注入 ObjectMapper

    /**
     * 发送 JSON 字符串消息到 Direct 交换机指定的队列。
     *
     * @param jsonString 要发送的 JSON 字符串
     */
    public void sendJsonMessage(String jsonString) {
        try {
            // 将 JSON 字符串转换为字节数组
            byte[] messageBytes = jsonString.getBytes("UTF-8");
            // 使用 RabbitTemplate 发送字节数组消息
            rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_NAME, RabbitMQConfig.ROUTING_KEY, messageBytes);
            System.out.println("Sent JSON message: " + jsonString);

        } catch (IOException e) {
            System.err.println("Failed to send JSON message: " + e.getMessage());
        }
    }

    /**
     * 发送java对象转换成的json字符串到指定的队列
     * @param obj java对象
     */
    public void sendJsonObject(Object obj){
        try{
            String jsonString = objectMapper.writeValueAsString(obj);
            byte[] messageBytes = jsonString.getBytes("UTF-8");
            rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_NAME, RabbitMQConfig.ROUTING_KEY, messageBytes);
            System.out.println("Sent JSON message: " + jsonString);
        }catch (Exception e){
            System.err.println("Failed to send JSON message: " + e.getMessage());
        }
    }
}
