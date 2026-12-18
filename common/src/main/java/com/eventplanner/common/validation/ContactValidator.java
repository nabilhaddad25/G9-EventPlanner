package com.eventplanner.common.validation;

import com.eventplanner.common.entity.ContactDetails;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Validation rules for vendor contact details.
 * The same class is used by the client (to show errors while typing) and by the server
 * (to reject invalid updates), so both sides always agree on what is valid.
 */
public final class ContactValidator {

    public static final int NAME_MIN_LENGTH = 2;
    public static final int NAME_MAX_LENGTH = 50;
    public static final int EMAIL_MAX_LENGTH = 100;
    public static final int ADDRESS_MAX_LENGTH = 100;

    /** Letters of any language (Hebrew, Arabic, English...), spaces and . ' " - ׳ ״ */
    private static final Pattern NAME_PATTERN = Pattern.compile("^[\\p{L}\\p{M} .'\"\\-\u05F3\u05F4]+$");
    /** Israeli number, digits only: 0 + 8 digits (landline, e.g. 04-8123456) or 0 + 9 digits (mobile, 050-1234567). */
    private static final Pattern PHONE_DIGITS_PATTERN = Pattern.compile("^0\\d{8,9}$");
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}$");
    private static final Pattern PHONE_SEPARATORS = Pattern.compile("[\\s\\-().]");
    private static final Pattern MULTIPLE_SPACES = Pattern.compile("\\s+");

    private ContactValidator() {
    }

    /**
     * Validates all fields.
     *
     * @return field -> Hebrew error message; an empty map means the details are valid
     */
    public static Map<ContactField, String> validate(ContactDetails details) {
        Map<ContactField, String> errors = new EnumMap<>(ContactField.class);
        putIfError(errors, ContactField.CONTACT_NAME, validateContactName(details.getContactName()));
        putIfError(errors, ContactField.PHONE, validatePhone(details.getPhone()));
        putIfError(errors, ContactField.EMAIL, validateEmail(details.getEmail()));
        putIfError(errors, ContactField.ADDRESS, validateAddress(details.getAddress()));
        return Collections.unmodifiableMap(errors);
    }

    public static boolean isValid(ContactDetails details) {
        return validate(details).isEmpty();
    }

    /** @return error message, or {@code null} when valid */
    public static String validateContactName(String value) {
        String name = trim(value);
        if (name.isEmpty()) {
            return "יש להזין שם של איש קשר";
        }
        if (name.length() < NAME_MIN_LENGTH) {
            return "השם קצר מדי (לפחות " + NAME_MIN_LENGTH + " תווים)";
        }
        if (name.length() > NAME_MAX_LENGTH) {
            return "השם ארוך מדי (עד " + NAME_MAX_LENGTH + " תווים)";
        }
        if (!NAME_PATTERN.matcher(name).matches()) {
            return "השם יכול להכיל אותיות, רווחים והתווים ' \" - . בלבד";
        }
        return null;
    }

    /** @return error message, or {@code null} when valid */
    public static String validatePhone(String value) {
        String phone = trim(value);
        if (phone.isEmpty()) {
            return "יש להזין מספר טלפון";
        }
        if (!PHONE_DIGITS_PATTERN.matcher(toPhoneDigits(phone)).matches()) {
            return "מספר טלפון לא תקין (לדוגמה: 050-1234567 או 04-8123456)";
        }
        return null;
    }

    /** @return error message, or {@code null} when valid */
    public static String validateEmail(String value) {
        String email = trim(value);
        if (email.isEmpty()) {
            return "יש להזין כתובת אימייל";
        }
        if (email.length() > EMAIL_MAX_LENGTH) {
            return "כתובת האימייל ארוכה מדי (עד " + EMAIL_MAX_LENGTH + " תווים)";
        }
        if (email.contains("..") || !EMAIL_PATTERN.matcher(email).matches()) {
            return "כתובת אימייל לא תקינה (לדוגמה: name@example.com)";
        }
        return null;
    }

    /** Address is optional. @return error message, or {@code null} when valid */
    public static String validateAddress(String value) {
        String address = trim(value);
        if (address.length() > ADDRESS_MAX_LENGTH) {
            return "הכתובת ארוכה מדי (עד " + ADDRESS_MAX_LENGTH + " תווים)";
        }
        return null;
    }

    /**
     * Returns the canonical form that is sent to and stored by the server: trimmed values,
     * single spaces inside the name, and the phone in the format 050-1234567 when it is valid.
     */
    public static ContactDetails normalize(ContactDetails details) {
        String name = MULTIPLE_SPACES.matcher(trim(details.getContactName())).replaceAll(" ");
        return new ContactDetails(
                name,
                normalizePhone(details.getPhone()),
                trim(details.getEmail()),
                trim(details.getAddress()));
    }

    /** "0501234567", "050 123 4567", "+972-50-1234567" -> "050-1234567". Invalid input is only trimmed. */
    public static String normalizePhone(String value) {
        String phone = trim(value);
        String digits = toPhoneDigits(phone);
        if (!PHONE_DIGITS_PATTERN.matcher(digits).matches()) {
            return phone;
        }
        int prefixLength = digits.length() == 10 ? 3 : 2;
        return digits.substring(0, prefixLength) + "-" + digits.substring(prefixLength);
    }

    /** Removes separators and turns an international +972 prefix into a leading 0. */
    private static String toPhoneDigits(String phone) {
        String digits = PHONE_SEPARATORS.matcher(phone).replaceAll("");
        if (digits.startsWith("+972")) {
            digits = "0" + digits.substring(4);
        } else if (digits.startsWith("972") && digits.length() >= 11) {
            digits = "0" + digits.substring(3);
        }
        return digits;
    }

    private static String trim(String value) {
        return value == null ? "" : value.strip();
    }

    private static void putIfError(Map<ContactField, String> errors, ContactField field, String error) {
        if (error != null) {
            errors.put(field, error);
        }
    }
}
