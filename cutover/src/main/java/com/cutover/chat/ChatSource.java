package com.cutover.chat;

import java.util.List;

/**
 * Reads messages from the progress-report chat room of the company messenger.
 * Implement this once and register it as a Spring bean; {@link ChatMonitor} calls
 * {@link #fetch()} every 10 seconds (chat.poll-ms) and the messages are applied to the
 * board exactly like messages pasted on the admin page (same parsing rules, duplicates skipped).
 *
 * <pre>{@code
 * @Component
 * public class MessengerChatSource implements ChatSource {
 *
 *     private final MessengerClient messenger;   // your existing messenger API class
 *
 *     public MessengerChatSource(MessengerClient messenger) { this.messenger = messenger; }
 *
 *     @Override
 *     public List<ChatMessage> fetch() {
 *         return messenger.getMessages("도상", LocalDate.now()).stream()
 *                 .map(m -> new ChatMessage(m.getMsgId(), m.getSenderName(), m.getContent(), m.getSendDt()))
 *                 .toList();
 *     }
 * }
 * }</pre>
 *
 * Returning the whole day's messages every time is fine: messages already received (same id) are skipped.
 * Put the class under package com.cutover, or list its package in cutover.scan-packages (db.yml).
 * If it throws, the admin page shows the error and the next poll tries again.
 */
public interface ChatSource {

    /** Recent messages of the room, any order. Called from a single background thread. */
    List<ChatMessage> fetch() throws Exception;
}
