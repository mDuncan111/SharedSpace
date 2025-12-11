package coms309.sharedspace.service;

import com.sendgrid.SendGrid;
import com.sendgrid.Request;
import com.sendgrid.Response;
import com.sendgrid.Method;
import com.sendgrid.helpers.mail.objects.Email;
import com.sendgrid.helpers.mail.Mail;
import com.sendgrid.helpers.mail.objects.Content;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.io.IOException;

@Service
public class EmailService {

    @Value("${sendgrid.api.key}")
    private String sendGridApiKey;

    @Value("${app.email.from:noreply@sharedspace.com}")
    private String fromEmail;

    /**
     * Send an email using SendGrid
     *
     * @param toEmail   Recipient email address
     * @param subject   Email subject
     * @param content   Email body content (HTML)
     * @return true if email was sent successfully, false otherwise
     */
    public boolean sendEmail(String toEmail, String subject, String content) {
        try {
            Email from = new Email(fromEmail);
            Email to = new Email(toEmail);
            Content emailContent = new Content("text/html", content);
            Mail mail = new Mail(from, subject, to, emailContent);

            SendGrid sg = new SendGrid(sendGridApiKey);
            Request request = new Request();
            request.setMethod(Method.POST);
            request.setEndpoint("mail/send");
            request.setBody(mail.build());

            Response response = sg.api(request);

            // Check if response is successful (2xx status code)
            int statusCode = response.getStatusCode();
            if (statusCode >= 200 && statusCode < 300) {
                System.out.println("Email sent successfully to " + toEmail);
                return true;
            } else {
                System.err.println("Failed to send email to " + toEmail + ". Status code: " + statusCode);
                System.err.println("Response: " + response.getBody());
                return false;
            }
        } catch (IOException ex) {
            System.err.println("Error sending email to " + toEmail + ": " + ex.getMessage());
            ex.printStackTrace();
            return false;
        }
    }

    /**
     * Send a notification email for a chore
     */
    public boolean sendChoreNotificationEmail(String toEmail, String choreTitle, String message) {
        String subject = "Chore Notification: " + choreTitle;
        String htmlContent = buildEmailTemplate(subject, message, "Chore Update");
        return sendEmail(toEmail, subject, htmlContent);
    }

    /**
     * Send a notification email for groceries
     */
    public boolean sendGroceryNotificationEmail(String toEmail, String groceryItem, String message) {
        String subject = "Grocery Update: " + groceryItem;
        String htmlContent = buildEmailTemplate(subject, message, "Grocery Update");
        return sendEmail(toEmail, subject, htmlContent);
    }

    /**
     * Send a notification email for maintenance requests
     */
    public boolean sendMaintenanceNotificationEmail(String toEmail, String title, String message) {
        String subject = "Maintenance Request: " + title;
        String htmlContent = buildEmailTemplate(subject, message, "Maintenance Request");
        return sendEmail(toEmail, subject, htmlContent);
    }

    /**
     * Send a notification email for payment updates
     */
    public boolean sendPaymentNotificationEmail(String toEmail, String title, String message) {
        String subject = "Payment Update: " + title;
        String htmlContent = buildEmailTemplate(subject, message, "Payment Update");
        return sendEmail(toEmail, subject, htmlContent);
    }

    /**
     * Build an HTML email template
     */
    private String buildEmailTemplate(String title, String message, String category) {
        return "<!DOCTYPE html>" +
                "<html lang='en'>" +
                "<head>" +
                "<meta charset='UTF-8'>" +
                "<meta name='viewport' content='width=device-width, initial-scale=1.0'>" +
                "<style>" +
                "body { font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; line-height: 1.6; color: #333; margin: 0; padding: 0; background-color: #f5f5f5; }" +
                ".container { max-width: 600px; margin: 20px auto; background-color: white; border-radius: 8px; box-shadow: 0 2px 4px rgba(0,0,0,0.1); overflow: hidden; }" +
                ".header { background: linear-gradient(135deg, #4CAF50 0%, #45a049 100%); color: white; padding: 30px 20px; text-align: center; }" +
                ".header h2 { margin: 0; font-size: 28px; font-weight: 300; letter-spacing: 0.5px; }" +
                ".body { padding: 30px 20px; }" +
                ".title { font-size: 20px; font-weight: 600; color: #2c3e50; margin: 0 0 20px 0; }" +
                ".category { background-color: #e8f5e9; padding: 12px 15px; margin: 15px 0; border-left: 4px solid #4CAF50; border-radius: 4px; font-weight: 500; color: #2e7d32; }" +
                ".message { font-size: 14px; color: #555; margin: 15px 0; white-space: pre-wrap; word-wrap: break-word; }" +
                ".footer { background-color: #fafafa; padding: 20px; text-align: center; border-top: 1px solid #e0e0e0; }" +
                ".footer p { margin: 5px 0; font-size: 12px; color: #888; }" +
                ".footer a { color: #4CAF50; text-decoration: none; }" +
                ".footer a:hover { text-decoration: underline; }" +
                "</style>" +
                "</head>" +
                "<body>" +
                "<div class='container'>" +
                "<div class='header'>" +
                "<h2>SharedSpace</h2>" +
                "</div>" +
                "<div class='body'>" +
                "<h3 class='title'>" + title + "</h3>" +
                "<div class='category'>" + category + "</div>" +
                "<p class='message'>" + message + "</p>" +
                "</div>" +
                "<div class='footer'>" +
                "<p>This is an automated notification from SharedSpace</p>" +
                "<p>You can manage your notification preferences in your account settings</p>" +
                "</div>" +
                "</div>" +
                "</body>" +
                "</html>";
    }
}

