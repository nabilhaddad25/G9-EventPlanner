package com.eventplanner.common.protocol;

import java.io.Serializable;

/**
 * Request box for LOGIN (PB-03): the user name and password the user typed.
 * toString leaves the password out, so it never appears in the server's log.
 */

public class LoginRequest implements Serializable {
	
	private static final long serialVersionUID = 1L;
	private final String username;
	private final String password;
	
	
	public LoginRequest(String username, String password) {
		this.username = username;
		this.password = password;
	}


	public String getUsername() {
		return username;
	}


	public String getPassword() {
		return password;
	}


	@Override
	public String toString() {
		return "LoginRequest [username=" + username + "]";
	}
	

}
