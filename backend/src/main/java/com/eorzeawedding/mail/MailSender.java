package com.eorzeawedding.mail;

/** 메일을 보낸다. 로컬은 로그에 찍고, 운영은 Resend 로 보낸다. */
public interface MailSender {

    void send(String to, String subject, String text);
}
