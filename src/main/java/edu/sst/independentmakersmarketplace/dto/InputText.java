package edu.sst.independentmakersmarketplace.dto;

import java.util.List;

final class InputText {
    private InputText() {}

    static String clean(String value) {
        return value == null ? null : value.strip();
    }

    static List<String> tags(List<String> values) {
        return values == null ? null : values.stream().map(InputText::clean).toList();
    }
}