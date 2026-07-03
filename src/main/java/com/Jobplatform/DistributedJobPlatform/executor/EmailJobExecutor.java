package com.Jobplatform.DistributedJobPlatform.executor;


import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
public class EmailJobExecutor implements JobExecutor {

    private final JavaMailSender mailSender;
    private final ObjectMapper objectMapper;

    @Autowired
    public EmailJobExecutor(JavaMailSender mailSender, ObjectMapper objectMapper) {
        this.mailSender = mailSender;
        this.objectMapper = objectMapper;
    }

    @Override
    public String getSupportedType() {
        return "SEND_EMAIL";
    }

    @Override
    public JobExecutionResult execute(String payload) throws JobExecutionException {
        try {
            JsonNode node = objectMapper.readTree(payload);

            String to = node.get("to").asText();
            String subject = node.get("subject").asText();
            String body = node.get("body").asText();

            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom("kunalcodes123@gmail.com");
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);

            String resultJson = String.format(
                    "{\"to\":\"%s\",\"subject\":\"%s\",\"deliveredAt\":\"%s\"}",
                    to, subject, java.time.LocalDateTime.now()
            );

            return JobExecutionResult.builder()
                    .success(true)
                    .resultData(resultJson)
                    .message("Email sent successfully to " + to)
                    .build();

        } catch (Exception e) {
            throw new JobExecutionException("Failed to send email: " + e.getMessage(), e);
        }
    }
}
