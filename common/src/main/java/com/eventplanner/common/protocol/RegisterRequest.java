package com.eventplanner.common.protocol;

import java.io.Serializable;

/**
 * Request box for REGISTER (PB-02): the details from the registration form.
 * vendor = false creates a customer; vendor = true creates a vendor that waits
 * for the administrator's approval. toString leaves the password out, so it
 * never appears in the server's log.
 */
public class RegisterRequest implements Serializable {

	private static final long serialVersionUID = 1L;
	private final String username;
	private final String password;
	private final String fullName;
	private final String email;
	private final String phone;
	private final boolean vendor;

	public RegisterRequest(String username, String password, String fullName, String email, String phone,
			boolean vendor) {
		this.username = username;
		this.password = password;
		this.fullName = fullName;
		this.email = email;
		this.phone = phone;
		this.vendor = vendor;
	}

	public String getUsername() {
		return username;
	}

	public String getPassword() {
		return password;
	}

	public String getFullName() {
		return fullName;
	}

	public String getEmail() {
		return email;
	}

	public String getPhone() {
		return phone;
	}

	public boolean isVendor() {
		return vendor;
	}

	@Override
	public String toString() {
		return "RegisterRequest [username=" + username + ", fullName=" + fullName + ", email=" + email + ", phone="
				+ phone + ", vendor=" + vendor + "]";
	}
}