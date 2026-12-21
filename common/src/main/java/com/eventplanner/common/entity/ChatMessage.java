package com.eventplanner.common.entity;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * One message in the internal chat of a negotiation (SUC-10).
 * senderId is the user (customer or vendor) who wrote it.
 */
public class ChatMessage implements Serializable {

	private static final long serialVersionUID = 1L;
	private int id;
	private String content;
	private LocalDateTime sentAt;
	private int senderId;
	public ChatMessage(int id, String content, LocalDateTime sentAt, int senderId) {
		this.id = id;
		this.content = content;
		this.sentAt = sentAt;
		this.senderId = senderId;
	}
	public int getId() {
		return id;
	}
	public void setId(int id) {
		this.id = id;
	}
	public String getContent() {
		return content;
	}
	public void setContent(String content) {
		this.content = content;
	}
	public LocalDateTime getSentAt() {
		return sentAt;
	}
	public void setSentAt(LocalDateTime sentAt) {
		this.sentAt = sentAt;
	}
	public int getSenderId() {
		return senderId;
	}
	public void setSenderId(int senderId) {
		this.senderId = senderId;
	}
	@Override
	public String toString() {
		return "ChatMessage [id=" + id + ", content=" + content + ", sentAt=" + sentAt + ", senderId=" + senderId + "]";
	}

}
