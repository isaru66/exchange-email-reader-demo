package com.example.imap.mail;

import jakarta.mail.*;
import jakarta.mail.internet.MimeMultipart;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Processes and extracts information from email messages.
 * Handles multipart messages, attachments, and different content types.
 */
public class MessageProcessor {
    
    private static final Logger logger = LoggerFactory.getLogger(MessageProcessor.class);

    /**
     * Represents a processed email message with extracted information.
     */
    public static class EmailMessage {
        private String subject;
        private String from;
        private String[] to;
        private String[] cc;
        private String[] bcc;
        private Date receivedDate;
        private Date sentDate;
        private String textBody;
        private String htmlBody;
        private List<String> attachmentNames;
        private boolean hasAttachments;

        public EmailMessage() {
            this.attachmentNames = new ArrayList<>();
        }

        // Getters and setters
        public String getSubject() { return subject; }
        public void setSubject(String subject) { this.subject = subject; }

        public String getFrom() { return from; }
        public void setFrom(String from) { this.from = from; }

        public String[] getTo() { return to; }
        public void setTo(String[] to) { this.to = to; }

        public String[] getCc() { return cc; }
        public void setCc(String[] cc) { this.cc = cc; }

        public String[] getBcc() { return bcc; }
        public void setBcc(String[] bcc) { this.bcc = bcc; }

        public Date getReceivedDate() { return receivedDate; }
        public void setReceivedDate(Date receivedDate) { this.receivedDate = receivedDate; }

        public Date getSentDate() { return sentDate; }
        public void setSentDate(Date sentDate) { this.sentDate = sentDate; }

        public String getTextBody() { return textBody; }
        public void setTextBody(String textBody) { this.textBody = textBody; }

        public String getHtmlBody() { return htmlBody; }
        public void setHtmlBody(String htmlBody) { this.htmlBody = htmlBody; }

        public List<String> getAttachmentNames() { return attachmentNames; }
        public void setAttachmentNames(List<String> attachmentNames) { this.attachmentNames = attachmentNames; }

        public boolean hasAttachments() { return hasAttachments; }
        public void setHasAttachments(boolean hasAttachments) { this.hasAttachments = hasAttachments; }

        @Override
        public String toString() {
            return "EmailMessage{" +
                    "subject='" + subject + '\'' +
                    ", from='" + from + '\'' +
                    ", receivedDate=" + receivedDate +
                    ", hasAttachments=" + hasAttachments +
                    ", attachmentCount=" + attachmentNames.size() +
                    '}';
        }
    }

    /**
     * Processes a message and extracts all relevant information.
     * 
     * @param message The message to process
     * @return Processed email message
     * @throws MessagingException if message processing fails
     */
    public EmailMessage processMessage(Message message) throws MessagingException {
        EmailMessage email = new EmailMessage();

        try {
            // Extract basic headers
            email.setSubject(message.getSubject());
            email.setFrom(addressesToString(message.getFrom()));
            email.setTo(addressesToArray(message.getRecipients(Message.RecipientType.TO)));
            email.setCc(addressesToArray(message.getRecipients(Message.RecipientType.CC)));
            email.setBcc(addressesToArray(message.getRecipients(Message.RecipientType.BCC)));
            email.setReceivedDate(message.getReceivedDate());
            email.setSentDate(message.getSentDate());

            // Process message content
            processContent(message, email);

            logger.debug("Processed message: {}", email.getSubject());

        } catch (IOException e) {
            logger.error("Error processing message content", e);
            throw new MessagingException("Failed to process message content", e);
        }

        return email;
    }

    /**
     * Converts Address array to comma-separated string.
     */
    private String addressesToString(Address[] addresses) {
        if (addresses == null || addresses.length == 0) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < addresses.length; i++) {
            if (i > 0) sb.append(", ");
            sb.append(addresses[i].toString());
        }
        return sb.toString();
    }

    /**
     * Converts Address array to String array.
     */
    private String[] addressesToArray(Address[] addresses) {
        if (addresses == null || addresses.length == 0) {
            return new String[0];
        }
        String[] result = new String[addresses.length];
        for (int i = 0; i < addresses.length; i++) {
            result[i] = addresses[i].toString();
        }
        return result;
    }

    /**
     * Processes message content, handling both simple and multipart messages.
     */
    private void processContent(Part part, EmailMessage email) throws MessagingException, IOException {
        Object content = part.getContent();

        if (content instanceof String) {
            // Simple text content
            String text = (String) content;
            if (part.isMimeType("text/plain")) {
                email.setTextBody(text);
            } else if (part.isMimeType("text/html")) {
                email.setHtmlBody(text);
            }

        } else if (content instanceof MimeMultipart) {
            // Multipart content
            MimeMultipart multipart = (MimeMultipart) content;
            processMultipart(multipart, email);
        }
    }

    /**
     * Processes multipart message content.
     */
    private void processMultipart(MimeMultipart multipart, EmailMessage email) 
            throws MessagingException, IOException {
        
        int count = multipart.getCount();
        
        for (int i = 0; i < count; i++) {
            BodyPart bodyPart = multipart.getBodyPart(i);
            
            if (Part.ATTACHMENT.equalsIgnoreCase(bodyPart.getDisposition())) {
                // Handle attachment
                handleAttachment(bodyPart, email);
                
            } else if (bodyPart.isMimeType("text/plain")) {
                // Plain text body
                if (email.getTextBody() == null) {
                    email.setTextBody(bodyPart.getContent().toString());
                }
                
            } else if (bodyPart.isMimeType("text/html")) {
                // HTML body
                if (email.getHtmlBody() == null) {
                    email.setHtmlBody(bodyPart.getContent().toString());
                }
                
            } else if (bodyPart.getContent() instanceof MimeMultipart) {
                // Nested multipart
                processMultipart((MimeMultipart) bodyPart.getContent(), email);
            }
        }
    }

    /**
     * Handles attachment information.
     */
    private void handleAttachment(BodyPart bodyPart, EmailMessage email) throws MessagingException {
        String fileName = bodyPart.getFileName();
        if (fileName != null && !fileName.isEmpty()) {
            email.getAttachmentNames().add(fileName);
            email.setHasAttachments(true);
            logger.debug("Found attachment: {}", fileName);
        }
    }

    /**
     * Prints message details to console.
     */
    public void printMessage(EmailMessage email) {
        System.out.println("=".repeat(80));
        System.out.println("Subject: " + email.getSubject());
        System.out.println("From: " + email.getFrom());
        
        if (email.getTo() != null && email.getTo().length > 0) {
            System.out.println("To: " + String.join(", ", email.getTo()));
        }
        
        if (email.getCc() != null && email.getCc().length > 0) {
            System.out.println("Cc: " + String.join(", ", email.getCc()));
        }
        
        System.out.println("Received: " + email.getReceivedDate());
        System.out.println("Sent: " + email.getSentDate());
        
        if (email.hasAttachments()) {
            System.out.println("Attachments: " + String.join(", ", email.getAttachmentNames()));
        }
        
        System.out.println("\nBody (Text):");
        if (email.getTextBody() != null) {
            String preview = email.getTextBody().substring(
                0, Math.min(200, email.getTextBody().length())
            );
            System.out.println(preview + (email.getTextBody().length() > 200 ? "..." : ""));
        } else {
            System.out.println("(No text body)");
        }
        
        System.out.println("=".repeat(80));
    }
}
