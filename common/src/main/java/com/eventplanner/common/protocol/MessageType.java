package com.eventplanner.common.protocol;

/**
 * Every message exchanged between client and server.
 *
 * <pre>
 * Client -> Server
 *   GET_ALL_VENDORS        payload: none
 *   UPDATE_VENDOR_CONTACT  payload: UpdateContactRequest
 *
 * Server -> Client
 *   VENDOR_LIST            payload: ArrayList&lt;Vendor&gt;   (reply to GET_ALL_VENDORS, and broadcast after an update)
 *   UPDATE_SUCCESS         payload: Vendor (as saved)     text: optional success message
 *   UPDATE_FAILED          payload: Integer vendorId      text: reason, shown to the user
 *   ERROR                  payload: none                  text: reason, shown to the user
 * </pre>
 */
public enum MessageType {
    // client -> server
    GET_ALL_VENDORS,
    UPDATE_VENDOR_CONTACT,

    // server -> client
    VENDOR_LIST,
    UPDATE_SUCCESS,
    UPDATE_FAILED,
    ERROR
}
