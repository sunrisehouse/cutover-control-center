package com.cutover.chat;

import java.time.LocalDateTime;

/** One messenger message. Fill what you have; text is required, id strongly recommended. */
public class ChatMessage {
    /** Messenger message id (unique). If null, sender + sentAt + text is used to skip duplicates. */
    public String id;
    /** Room (optional, for display). */
    public String room;
    /** Sender name. Used to tell apart teams/reporters when the same scenario ID exists for several teams. */
    public String sender;
    /** Message body as shown in the messenger. Required. */
    public String text;
    /** When the message was sent. Used as the actual start/finish time. If null, the time in the text is used. */
    public LocalDateTime sentAt;
    /** When the message reached the messenger (optional). Used only to skip messages from before a progress reset when sentAt is empty. */
    public LocalDateTime postedAt;

    public ChatMessage() {
    }

    public ChatMessage(String id, String sender, String text, LocalDateTime sentAt) {
        this.id = id;
        this.sender = sender;
        this.text = text;
        this.sentAt = sentAt;
    }

    String key() {
        return id != null ? id : sender + "|" + sentAt + "|" + text;
    }
}
