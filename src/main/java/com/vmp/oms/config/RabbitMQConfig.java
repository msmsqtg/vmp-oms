package com.vmp.oms.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    // 队列名称
    public static final String QUEUE_NAME = "xbox.direct.gb_m_invite_sign_in";

    // 交换机名称
    public static final String EXCHANGE_NAME = "xbox.direct.gb_m_invite_sign_in";

    // 路由键（绑定键）设置为空字符串
    public static final String ROUTING_KEY = "";

    // 创建队列 Bean
    @Bean
    public Queue queue() {
        return new Queue(QUEUE_NAME, true);
    }

    // 创建 Direct 交换机 Bean
    @Bean
    public DirectExchange directExchange() {
        return new DirectExchange(EXCHANGE_NAME, true, false);
    }

    // 将队列绑定到交换机，并设置空的路由键
    @Bean
    public Binding binding(Queue queue, DirectExchange exchange) {
        return BindingBuilder.bind(queue).to(exchange).with(ROUTING_KEY);
    }
}
