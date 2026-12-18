package com.eventplanner.client.boundary;

/**
 * One entry of a filter drop-down. {@code value == null} is the "all" entry, so the drop-down
 * always shows a visible label (a ComboBox with a null value shows an empty box).
 */
record FilterOption<T>(T value, String label) {

    @Override
    public String toString() {
        return label;
    }
}
