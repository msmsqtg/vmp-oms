package com.vmp.oms.service.impl.mq;

import com.vmp.oms.utils.cron.ApplicationContextUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;
import java.util.Arrays;

@Component
public class MessageSender implements CommandLineRunner {
    private static final Logger logger = LoggerFactory.getLogger(MessageSender.class);
    private ApplicationContext applicationContext;
    @Override
    public void run(String... args) throws Exception {
        logger.info("Command line arguments: " + Arrays.toString(args));
        String jsonString = "";
        if (args != null && args.length > 0) {
            for (String arg : args) {
                logger.info("Argument: " + arg);
                jsonString = arg;
            }
        } else {
            logger.error("No command line arguments provided.");
        }
        applicationContext = ApplicationContextUtils.getApplicationContext();
        MessageProducer messageProducer = applicationContext.getBean(MessageProducer.class);
        logger.info("推送的核销数据:{}",jsonString);
        messageProducer.sendJsonMessage(jsonString);
    }
}
