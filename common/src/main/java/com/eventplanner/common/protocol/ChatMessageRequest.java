package com.eventplanner.common.protocol;

import java.io.Serializable;

/**
 * Payload of SEND_CHAT_MESSAGE: the negotiation, the sender
 * and the text of a new chat message.
 */
public class ChatMessageRequest implements Serializable  {
	
	private static final long serialVersionUID = 1L;
	private final int negotiationId;
	private final int senderId;
	private final String content;
	
	public ChatMessageRequest(int negotiationId, int senderId, String content) {
		this.negotiationId=negotiationId;
		this.senderId=senderId;
		this.content=content;
		}
	public int getNegotiationId(){
		return negotiationId;
	}
	public int getSenderId() {
		return senderId;
	}
	public String getContent() {
		return content;
	}
	@Override
	public String toString() {
		return "ChatMessageRequest [negotiationId=" + negotiationId + ", senderId=" + senderId + ", content=" + content
				+ "]";
	}
	
	

}
