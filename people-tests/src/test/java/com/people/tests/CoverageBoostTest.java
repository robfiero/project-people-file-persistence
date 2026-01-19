package com.people.tests;

import com.people.api.PeopleApi;
import com.people.cli.CliArgs;
import com.people.cli.SeedData;
import com.people.cli.data.DataJson;
import com.people.cli.data.DataSnapshot;
import com.people.cli.data.JsonParser;
import com.people.domain.Address;
import com.people.domain.AddressType;
import com.people.domain.Gender;
import com.people.domain.PreferredGender;
import com.people.domain.PreferredGenderType;
import com.people.domain.RelationshipType;
import com.people.service.PeopleService;
import com.people.service.Validators;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class CoverageBoostTest {

    @Test
    void seedDataPopulatesLargeDataset() {
        PeopleApi api = PeopleService.createInMemory();

        SeedData.populate(api);

        assertEquals(1000, api.listPeople().size());
        assertEquals(3000, api.listAddressesFiltered(null, null, null, null).size());
        assertEquals(2000, api.listAllEmployments().size());
        assertEquals(10000, totalRelationships(api));
    }

    @Test
    void cliArgsParsesAndValidates() {
        Map<String, String> parsed = CliArgs.parse(List.of("--first=Ada", "--last", "Lovelace", "--flag", "true"));
        assertEquals("Ada", CliArgs.require(parsed, "first"));
        assertEquals("Lovelace", CliArgs.require(parsed, "last"));
        assertTrue(CliArgs.parseBoolean(parsed, "flag"));
        assertEquals(Gender.NON_BINARY, CliArgs.parseEnum(Gender.class, "non-binary"));

        assertThrows(IllegalArgumentException.class, () -> CliArgs.parse(List.of("--bad")));
        assertThrows(IllegalArgumentException.class, () -> CliArgs.parseDate(Map.of("dob", "1999-01-01"), "dob"));
    }

    @Test
    void jsonParserCoversNumbersAndEscapes() {
        Object parsed = JsonParser.parse("{\"value\":-12.5e2,\"text\":\"line\\n\\tend\"}");
        assertNotNull(parsed);

        assertThrows(IllegalArgumentException.class, () -> JsonParser.parse("{\"bad\":\"\\q\"}"));
        assertThrows(IllegalArgumentException.class, () -> JsonParser.parse("{\"bad\":tru}"));
        assertThrows(IllegalArgumentException.class, () -> JsonParser.parse("{\"bad\":nul}"));
        assertThrows(IllegalArgumentException.class, () -> JsonParser.parse("{\"bad\":1.2.3}"));
        assertThrows(IllegalArgumentException.class, () -> JsonParser.parse("{\"bad\":\"unterminated}"));
        assertThrows(IllegalArgumentException.class, () -> JsonParser.parse("{\"bad\":\"\\u00ZZ\"}"));
        assertThrows(IllegalArgumentException.class, () -> JsonParser.parse("{\"bad\":1} trailing"));
        assertThrows(IllegalArgumentException.class, () -> JsonParser.parse("{\"bad\":}"));
        assertThrows(IllegalArgumentException.class, () -> JsonParser.parse("{\"bad\":1,}"));
        assertThrows(IllegalArgumentException.class, () -> JsonParser.parse("{\"bad\":1 \"more\":2}"));

        Object emptyArray = JsonParser.parse("[]");
        assertNotNull(emptyArray);
        Object emptyObject = JsonParser.parse("{}");
        assertNotNull(emptyObject);
    }

    @Test
    void dataJsonRoundTripsAndStripsLeadingJunk() {
        DataSnapshot snapshot = new DataSnapshot(
                List.of(new DataSnapshot.PersonData(
                        "p1",
                        "Ada",
                        null,
                        "Lovelace",
                        "1815-12-10",
                        "FEMALE",
                        "FEMALE",
                        null,
                        null
                )),
                List.of(new DataSnapshot.AddressData(
                        "a1",
                        "p1",
                        "123 Main St",
                        "Boston",
                        "MA",
                        "02110",
                        "HOUSE",
                        null,
                        true,
                        true,
                        "0",
                        2,
                        1
                )),
                List.of(),
                List.of(new DataSnapshot.RelationshipData(
                        "r1",
                        "p1",
                        "p1",
                        RelationshipType.COUSIN.name()
                ))
        );

        String json = DataJson.write(snapshot);
        DataSnapshot parsed = DataJson.read(json);
        assertEquals(1, parsed.people().size());
        assertEquals(1, parsed.addresses().size());

        DataSnapshot parsedWithJunk = DataJson.read("D" + json);
        assertEquals(1, parsedWithJunk.people().size());
    }

    @Test
    void validatorsRejectBlankZip() {
        Address address = new Address("a1", "p1", "123 Main St", "Boston", "MA", " ",
                AddressType.HOUSE, null, true, true, BigDecimal.ZERO, 2, 1);
        assertThrows(IllegalArgumentException.class, () -> Validators.validateAddress(address));
    }

    @Test
    void validatorsRejectPersonAndEmploymentEdgeCases() {
        assertThrows(IllegalArgumentException.class, () -> Validators.validatePerson(
                new com.people.domain.Person("p1", "Ada", null, "Lovelace",
                        LocalDate.now().plusDays(1), Gender.FEMALE,
                        PreferredGender.of(PreferredGenderType.FEMALE), null)
        ));

        assertThrows(IllegalArgumentException.class, () -> Validators.validatePerson(
                new com.people.domain.Person("p1", "Ada", null, "Lovelace",
                        LocalDate.of(1815, 12, 10), Gender.FEMALE,
                        PreferredGender.of(PreferredGenderType.OTHER), " ")
        ));

        assertThrows(IllegalArgumentException.class, () -> Validators.validateEmployment(
                new com.people.domain.Employment("e1", "p1", "Acme", null, "1 Main St", "Engineer",
                        com.people.domain.PayType.SALARY, BigDecimal.valueOf(1000),
                        false, LocalDate.of(2020, 1, 1), LocalDate.of(2019, 1, 1))
        ));

        assertThrows(IllegalArgumentException.class, () -> Validators.validateEmployment(
                new com.people.domain.Employment("e1", "p1", "Acme", null, "1 Main St", "Engineer",
                        com.people.domain.PayType.SALARY, BigDecimal.valueOf(1000),
                        true, LocalDate.of(2020, 1, 1), LocalDate.of(2021, 1, 1))
        ));

        String tooLongName = "x".repeat(com.people.service.ValidationRules.NAME_MAX + 1);
        assertThrows(IllegalArgumentException.class, () -> Validators.validatePerson(
                new com.people.domain.Person("p1", tooLongName, null, "Lovelace",
                        LocalDate.of(1815, 12, 10), Gender.FEMALE,
                        PreferredGender.of(PreferredGenderType.FEMALE), null)
        ));

        assertThrows(IllegalArgumentException.class, () -> Validators.validateAddress(
                new Address("a1", "p1", "123 Main St", "Boston", "MA", "02110",
                        AddressType.HOUSE, null, true, true, new BigDecimal("10.123"), 2, 1)
        ));

        assertThrows(IllegalArgumentException.class, () -> Validators.validateAddress(
                new Address("a1", "p1", "123 Main St", "Boston", "MA", "02110",
                        AddressType.HOUSE, null, true, true, BigDecimal.valueOf(10),
                        com.people.service.ValidationRules.MAX_ROOMS + 1, 1)
        ));

        assertThrows(IllegalArgumentException.class, () -> Validators.validateAddress(
                new Address("a1", "p1", "123 Main St", "Boston", "MA", "ABCDE",
                        AddressType.HOUSE, null, true, true, BigDecimal.valueOf(10), 2, 1)
        ));
    }

    private int totalRelationships(PeopleApi api) {
        int total = 0;
        for (var person : api.listPeople()) {
            total += api.listRelationships(person.id()).size();
        }
        return total;
    }
}
