package com.eventplanner.common.entity;

import java.io.Serializable;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * One message in the internal chat of a negotiation (SUC-10).
 * senderId is the user (customer or vendor) who wrote it.
 */
@Entity
@Table(name = "chat_messages")
public class ChatMessage implements Serializable {

	private static final long serialVersionUID = 1L;
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private int id;

	private String content;

	@Column(name = "sent_at")
	private LocalDateTime sentAt;

	@Column(name = "sender_id")
	private int senderId;

	/** Needed by the ORM. */
	protected ChatMessage() {
	}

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
