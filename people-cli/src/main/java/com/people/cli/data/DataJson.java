package com.people.cli.data;

import com.people.cli.data.DataSnapshot.AddressData;
import com.people.cli.data.DataSnapshot.EmploymentData;
import com.people.cli.data.DataSnapshot.PersonData;
import com.people.cli.data.DataSnapshot.RelationshipData;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class DataJson {
    private DataJson() {
    }

    public static String write(DataSnapshot snapshot) {
        StringBuilder sb = new StringBuilder();
        sb.append("{");
        writeArrayField(sb, "people", snapshot.people(), DataJson::writePerson);
        sb.append(",");
        writeArrayField(sb, "addresses", snapshot.addresses(), DataJson::writeAddress);
        sb.append(",");
        writeArrayField(sb, "employments", snapshot.employments(), DataJson::writeEmployment);
        sb.append(",");
        writeArrayField(sb, "relationships", snapshot.relationships(), DataJson::writeRelationship);
        sb.append("}");
        return sb.toString();
    }

    public static DataSnapshot read(String json) {
        Object parsed = JsonParser.parse(stripLeadingJunk(json));
        if (!(parsed instanceof Map)) {
            throw new IllegalArgumentException("Expected JSON object");
        }
        Map<?, ?> root = (Map<?, ?>) parsed;
        List<PersonData> people = readPeople(listFrom(root, "people"));
        List<AddressData> addresses = readAddresses(listFrom(root, "addresses"));
        List<EmploymentData> employments = readEmployments(listFrom(root, "employments"));
        List<RelationshipData> relationships = readRelationships(listFrom(root, "relationships"));
        return new DataSnapshot(people, addresses, employments, relationships);
    }

    private static String stripLeadingJunk(String json) {
        if (json == null) {
            throw new IllegalArgumentException("JSON input is null");
        }
        int idx = 0;
        while (idx < json.length()) {
            char ch = json.charAt(idx);
            if (ch == '\uFEFF' || Character.isWhitespace(ch)) {
                idx++;
                continue;
            }
            if (ch == '{' || ch == '[') {
                break;
            }
            idx++;
        }
        if (idx >= json.length()) {
            throw new IllegalArgumentException("JSON input is empty");
        }
        return json.substring(idx);
    }

    private static void writeArrayField(StringBuilder sb, String field, List<?> items, ItemWriter writer) {
        sb.append("\"").append(escape(field)).append("\":[");
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) {
                sb.append(",");
            }
            writer.write(sb, items.get(i));
        }
        sb.append("]");
    }

    private static void writePerson(StringBuilder sb, Object value) {
        PersonData person = (PersonData) value;
        sb.append("{");
        writeStringField(sb, "id", person.id());
        sb.append(",");
        writeStringField(sb, "firstName", person.firstName());
        sb.append(",");
        writeStringField(sb, "middleName", person.middleName());
        sb.append(",");
        writeStringField(sb, "lastName", person.lastName());
        sb.append(",");
        writeStringField(sb, "dateOfBirth", person.dateOfBirth());
        sb.append(",");
        writeStringField(sb, "gender", person.gender());
        sb.append(",");
        writeStringField(sb, "preferredGenderType", person.preferredGenderType());
        sb.append(",");
        writeStringField(sb, "preferredGenderOther", person.preferredGenderOther());
        sb.append(",");
        writeStringField(sb, "picturePath", person.picturePath());
        sb.append("}");
    }

    private static void writeAddress(StringBuilder sb, Object value) {
        AddressData address = (AddressData) value;
        sb.append("{");
        writeStringField(sb, "id", address.id());
        sb.append(",");
        writeStringField(sb, "personId", address.personId());
        sb.append(",");
        writeStringField(sb, "address", address.address());
        sb.append(",");
        writeStringField(sb, "town", address.town());
        sb.append(",");
        writeStringField(sb, "state", address.state());
        sb.append(",");
        writeStringField(sb, "zip", address.zip());
        sb.append(",");
        writeStringField(sb, "type", address.type());
        sb.append(",");
        writeStringField(sb, "description", address.description());
        sb.append(",");
        writeBooleanField(sb, "owns", address.owns());
        sb.append(",");
        writeBooleanField(sb, "primary", address.primary());
        sb.append(",");
        writeStringField(sb, "monthlyPayment", address.monthlyPayment());
        sb.append(",");
        writeNumberField(sb, "bedrooms", address.bedrooms());
        sb.append(",");
        writeNumberField(sb, "bathrooms", address.bathrooms());
        sb.append("}");
    }

    private static void writeEmployment(StringBuilder sb, Object value) {
        EmploymentData employment = (EmploymentData) value;
        sb.append("{");
        writeStringField(sb, "id", employment.id());
        sb.append(",");
        writeStringField(sb, "personId", employment.personId());
        sb.append(",");
        writeStringField(sb, "name", employment.name());
        sb.append(",");
        writeStringField(sb, "description", employment.description());
        sb.append(",");
        writeStringField(sb, "address", employment.address());
        sb.append(",");
        writeStringField(sb, "jobTitle", employment.jobTitle());
        sb.append(",");
        writeStringField(sb, "payType", employment.payType());
        sb.append(",");
        writeStringField(sb, "rateOfPay", employment.rateOfPay());
        sb.append(",");
        writeBooleanField(sb, "currentEmployer", employment.currentEmployer());
        sb.append(",");
        writeStringField(sb, "startDate", employment.startDate());
        sb.append(",");
        writeStringField(sb, "endDate", employment.endDate());
        sb.append("}");
    }

    private static void writeRelationship(StringBuilder sb, Object value) {
        RelationshipData relationship = (RelationshipData) value;
        sb.append("{");
        writeStringField(sb, "id", relationship.id());
        sb.append(",");
        writeStringField(sb, "personId", relationship.personId());
        sb.append(",");
        writeStringField(sb, "relatedPersonId", relationship.relatedPersonId());
        sb.append(",");
        writeStringField(sb, "type", relationship.type());
        sb.append("}");
    }

    private static void writeStringField(StringBuilder sb, String field, String value) {
        sb.append("\"").append(escape(field)).append("\":");
        if (value == null) {
            sb.append("null");
        } else {
            sb.append("\"").append(escape(value)).append("\"");
        }
    }

    private static void writeNumberField(StringBuilder sb, String field, int value) {
        sb.append("\"").append(escape(field)).append("\":").append(value);
    }

    private static void writeBooleanField(StringBuilder sb, String field, boolean value) {
        sb.append("\"").append(escape(field)).append("\":").append(value);
    }

    private static String escape(String value) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            switch (ch) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (ch < 0x20) {
                        sb.append(String.format("\\u%04x", (int) ch));
                    } else {
                        sb.append(ch);
                    }
                }
            }
        }
        return sb.toString();
    }

    private static List<PersonData> readPeople(List<Object> items) {
        List<PersonData> people = new ArrayList<>();
        for (Object item : items) {
            Map<?, ?> map = asMap(item, "person");
            people.add(new PersonData(
                    string(map, "id"),
                    string(map, "firstName"),
                    string(map, "middleName"),
                    string(map, "lastName"),
                    string(map, "dateOfBirth"),
                    string(map, "gender"),
                    string(map, "preferredGenderType"),
                    string(map, "preferredGenderOther"),
                    string(map, "picturePath")
            ));
        }
        return people;
    }

    private static List<AddressData> readAddresses(List<Object> items) {
        List<AddressData> addresses = new ArrayList<>();
        for (Object item : items) {
            Map<?, ?> map = asMap(item, "address");
            addresses.add(new AddressData(
                    string(map, "id"),
                    string(map, "personId"),
                    string(map, "address"),
                    string(map, "town"),
                    string(map, "state"),
                    string(map, "zip"),
                    string(map, "type"),
                    string(map, "description"),
                    bool(map, "owns"),
                    bool(map, "primary"),
                    string(map, "monthlyPayment"),
                    integer(map, "bedrooms"),
                    integer(map, "bathrooms")
            ));
        }
        return addresses;
    }

    private static List<EmploymentData> readEmployments(List<Object> items) {
        List<EmploymentData> employments = new ArrayList<>();
        for (Object item : items) {
            Map<?, ?> map = asMap(item, "employment");
            employments.add(new EmploymentData(
                    string(map, "id"),
                    string(map, "personId"),
                    string(map, "name"),
                    string(map, "description"),
                    string(map, "address"),
                    string(map, "jobTitle"),
                    string(map, "payType"),
                    string(map, "rateOfPay"),
                    bool(map, "currentEmployer"),
                    string(map, "startDate"),
                    string(map, "endDate")
            ));
        }
        return employments;
    }

    private static List<RelationshipData> readRelationships(List<Object> items) {
        List<RelationshipData> relationships = new ArrayList<>();
        for (Object item : items) {
            Map<?, ?> map = asMap(item, "relationship");
            relationships.add(new RelationshipData(
                    string(map, "id"),
                    string(map, "personId"),
                    string(map, "relatedPersonId"),
                    string(map, "type")
            ));
        }
        return relationships;
    }

    private static Map<?, ?> asMap(Object item, String label) {
        if (!(item instanceof Map)) {
            throw new IllegalArgumentException("Expected JSON object for " + label);
        }
        return (Map<?, ?>) item;
    }

    private static List<Object> listFrom(Map<?, ?> root, String key) {
        Object value = root.get(key);
        if (value == null) {
            return List.of();
        }
        if (!(value instanceof List)) {
            throw new IllegalArgumentException("Expected array for " + key);
        }
        return (List<Object>) value;
    }

    private static String string(Map<?, ?> map, String key) {
        Object value = map.get(key);
        return value == null ? null : value.toString();
    }

    private static boolean bool(Map<?, ?> map, String key) {
        Object value = map.get(key);
        if (value == null) {
            return false;
        }
        if (value instanceof Boolean) {
            return (Boolean) value;
        }
        return Boolean.parseBoolean(value.toString());
    }

    private static int integer(Map<?, ?> map, String key) {
        Object value = map.get(key);
        if (value == null) {
            return 0;
        }
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        return new BigDecimal(value.toString()).intValue();
    }

    @FunctionalInterface
    private interface ItemWriter {
        void write(StringBuilder sb, Object value);
    }
}
