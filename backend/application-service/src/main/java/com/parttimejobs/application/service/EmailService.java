package com.parttimejobs.application.service;

import com.parttimejobs.application.dto.ApplicationNotification;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.util.StringUtils;
import org.springframework.web.util.HtmlUtils;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final boolean enabled;
    private final String from;
    private final String frontendUrl;

    public EmailService(ObjectProvider<JavaMailSender> mailSenderProvider,
                        @Value("${app.mail.enabled:false}") boolean enabled,
                        @Value("${app.mail.from:no-reply@parttime.local}") String from,
                        @Value("${app.mail.frontend-url:http://localhost:5173}") String frontendUrl) {
        this.mailSenderProvider = mailSenderProvider;
        this.enabled = enabled;
        this.from = from;
        this.frontendUrl = stripTrailingSlash(frontendUrl);
    }

    /**
     * Runs asynchronously only after the application row has been committed,
     * so a rolled-back application never produces an email.
     */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onApplicationSubmitted(ApplicationNotification notification) {
        String recipient = notification.posterEmail();

        if (!enabled) {
            log.info("[mail disabled] New application for \"{}\" would notify {} (applicant: {})",
                    notification.jobTitle(), recipient, notification.applicantEmail());
            return;
        }

        if (!StringUtils.hasText(recipient)) {
            log.warn("Cannot send application email for job {}: no poster or contact email",
                    notification.jobId());
            return;
        }

        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender == null) {
            log.warn("Mail is enabled but no JavaMailSender is configured. "
                    + "Set spring.mail.host / MAIL_HOST.");
            return;
        }

        try {
            MimeMessage mime = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mime, true, "UTF-8");
            helper.setFrom(from);
            helper.setTo(recipient);
            helper.setReplyTo(notification.applicantEmail());
            helper.setSubject(String.format("New applicant for \"%s\": %s is willing to work",
                    notification.jobTitle(), notification.applicantName()));
            helper.setText(buildText(notification), buildHtml(notification));
            mailSender.send(mime);
            log.info("Sent application email for job {} to {}", notification.jobId(), recipient);
        } catch (Exception ex) {
            // Email must never break the apply flow.
            log.error("Failed to send application email for job {} to {}",
                    notification.jobId(), recipient, ex);
        }
    }

    private String buildText(ApplicationNotification n) {
        StringBuilder text = new StringBuilder();
        text.append("Hi ").append(n.posterName()).append(",\n\n");
        text.append(n.applicantName())
                .append(" (").append(n.applicantEmail()).append(")")
                .append(" has applied for \"").append(n.jobTitle()).append("\"")
                .append(" at ").append(n.company())
                .append(" and is willing to work.\n\n");
        if (StringUtils.hasText(n.applicantPhone())) {
            text.append("Phone: ").append(n.applicantPhone()).append('\n');
        }
        if (StringUtils.hasText(n.message())) {
            text.append("\nMessage:\n").append(n.message()).append('\n');
        }
        text.append("\nReview the application: ").append(applicantsUrl(n)).append("\n\n");
        text.append("You are receiving this because you posted this job on PartTime.\n");
        return text.toString();
    }

    private String buildHtml(ApplicationNotification n) {
        String safePoster = escape(n.posterName());
        String safeApplicant = escape(n.applicantName());
        String safeEmail = escape(n.applicantEmail());
        String safeTitle = escape(n.jobTitle());
        String safeCompany = escape(n.company());
        String safePhone = escape(n.applicantPhone());
        String safeMessage = escape(n.message());
        String url = escape(applicantsUrl(n));

        StringBuilder html = new StringBuilder();
        html.append("<div style=\"font-family:Arial,Helvetica,sans-serif;max-width:600px;margin:0 auto;")
                .append("padding:24px;color:#0f172a;line-height:1.55\">")
                .append("<h2 style=\"margin:0 0 8px;font-size:20px\">New application received</h2>")
                .append("<p style=\"margin:0 0 16px;color:#475569\">Hi ")
                .append(safePoster).append(",</p>")
                .append("<p style=\"margin:0 0 16px\"><strong>").append(safeApplicant)
                .append("</strong> (<a href=\"mailto:").append(safeEmail)
                .append("\">").append(safeEmail).append("</a>) has applied for <strong>")
                .append(safeTitle).append("</strong> at <strong>").append(safeCompany)
                .append("</strong> and is willing to work.</p>");

        if (StringUtils.hasText(safePhone) || StringUtils.hasText(safeMessage)) {
            html.append("<table style=\"width:100%;border-collapse:collapse;margin:0 0 18px\">");
            if (StringUtils.hasText(safePhone)) {
                html.append("<tr><td style=\"padding:8px 0;color:#64748b;width:90px\">Phone</td>")
                        .append("<td style=\"padding:8px 0\">").append(safePhone).append("</td></tr>");
            }
            if (StringUtils.hasText(safeMessage)) {
                html.append("<tr><td style=\"padding:8px 0;color:#64748b;vertical-align:top\">Message</td>")
                        .append("<td style=\"padding:8px 0\">").append(safeMessage).append("</td></tr>");
            }
            html.append("</table>");
        }

        html.append("<p style=\"margin:0 0 20px\"><a href=\"").append(url)
                .append("\" style=\"display:inline-block;background:#4f46e5;color:#ffffff;")
                .append("padding:10px 18px;border-radius:8px;text-decoration:none;font-weight:600\">")
                .append("Review application</a></p>")
                .append("<p style=\"margin:0;color:#94a3b8;font-size:12px\">")
                .append("You are receiving this because you posted this job on PartTime.")
                .append("</p></div>");
        return html.toString();
    }

    private String applicantsUrl(ApplicationNotification n) {
        return frontendUrl + "/jobs/" + n.jobId() + "/applicants";
    }

    private static String escape(String value) {
        return value == null ? "" : HtmlUtils.htmlEscape(value);
    }

    private static String stripTrailingSlash(String value) {
        return value == null ? "" : value.replaceAll("/+$", "");
    }
}
