package com.people.tests;

import com.people.api.PeopleApi;
import com.people.cli.commands.AddressCommand;
import com.people.cli.commands.CompanyCommand;
import com.people.cli.commands.DataCommand;
import com.people.cli.commands.EmploymentCommand;
import com.people.cli.commands.PersonCommand;
import com.people.cli.commands.RelationshipCommand;
import com.people.domain.Address;
import com.people.domain.AddressType;
import com.people.domain.Gender;
import com.people.domain.Employment;
import com.people.domain.PayType;
import com.people.domain.Person;
import com.people.domain.PreferredGender;
import com.people.domain.PreferredGenderType;
import com.people.domain.Relationship;
import com.people.domain.RelationshipType;
import com.people.service.PeopleService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class CliCommandTest {

    @Test
    void addressCommandCrudAndList() {
        PeopleApi api = PeopleService.createInMemory();
        Person person = api.createPerson(samplePerson(null));
        AddressCommand command = new AddressCommand(api);

        Address created = (Address) command.execute(List.of(
                "create",
                "--person-id", person.id(),
                "--street", "123 Main St",
                "--town", "Boston",
                "--state", "MA",
                "--zip", "02110",
                "--type", "house",
                "--owns", "true",
                "--primary", "true",
                "--monthly-payment", "0",
                "--bedrooms", "3",
                "--bathrooms", "2",
                "--description", "Primary residence"
        ), null);
        assertNotNull(created.id());

        String getOutput = (String) command.execute(List.of(
                "get",
                "--person-id", person.id(),
                "--id", created.id()
        ), null);
        assertTrue(getOutput.contains("123 Main St"));

        Address updated = (Address) command.execute(List.of(
                "update",
                "--person-id", person.id(),
                "--id", created.id(),
                "--street", "123 Main St",
                "--town", "Cambridge",
                "--state", "MA",
                "--zip", "02139",
                "--type", "house",
                "--owns", "true",
                "--primary", "true",
                "--monthly-payment", "0",
                "--bedrooms", "3",
                "--bathrooms", "2",
                "--description", "Primary residence"
        ), null);
        assertEquals("Cambridge", updated.town());

        String listOutput = (String) command.execute(List.of(
                "list",
                "--person-id", person.id()
        ), null);
        assertTrue(listOutput.contains(created.id()));

        String countOutput = (String) command.execute(List.of("count"), null);
        assertEquals("1", countOutput);

        Address deleted = (Address) command.execute(List.of(
                "delete",
                "--person-id", person.id(),
                "--id", created.id()
        ), null);
        assertEquals(created.id(), deleted.id());

        String emptyList = (String) command.execute(List.of(
                "list",
                "--person-id", person.id()
        ), null);
        assertEquals("No addresses found.", emptyList);
    }

    @Test
    void addressCommandListFiltered() {
        PeopleApi api = PeopleService.createInMemory();
        AddressCommand command = new AddressCommand(api);
        Person person1 = api.createPerson(samplePerson(null));
        Person person2 = api.createPerson(samplePerson("Byron", LocalDate.of(1816, 1, 1)));

        command.execute(List.of(
                "create",
                "--person-id", person1.id(),
                "--street", "500 Oak St",
                "--town", "Madison",
                "--state", "WI",
                "--zip", "53703",
                "--type", "house",
                "--owns", "true",
                "--primary", "true",
                "--monthly-payment", "0",
                "--bedrooms", "4",
                "--bathrooms", "2"
        ), null);
        command.execute(List.of(
                "create",
                "--person-id", person2.id(),
                "--street", "99 Pine Ave",
                "--town", "Madison",
                "--state", "WI",
                "--zip", "53703",
                "--type", "apartment",
                "--owns", "false",
                "--primary", "true",
                "--monthly-payment", "1500",
                "--bedrooms", "2",
                "--bathrooms", "1"
        ), null);

        String filtered = (String) command.execute(List.of(
                "list",
                "--town", "Madison",
                "--state", "WI"
        ), null);
        assertTrue(filtered.contains("Madison"));
        assertTrue(filtered.contains("WI"));
    }

    @Test
    void addressCommandHelpAndUnknownAction() {
        PeopleApi api = PeopleService.createInMemory();
        AddressCommand command = new AddressCommand(api);

        String usage = (String) command.execute(List.of(), null);
        assertTrue(usage.contains("address create"));

        assertThrows(IllegalArgumentException.class, () -> command.execute(List.of("bogus"), null));
    }

    @Test
    void employmentCommandCrudAndList() {
        PeopleApi api = PeopleService.createInMemory();
        Person person = api.createPerson(samplePerson(null));
        EmploymentCommand command = new EmploymentCommand(api);

        Object created = command.execute(List.of(
                "create",
                "--person-id", person.id(),
                "--name", "Acme",
                "--address", "1 Main St",
                "--job-title", "Engineer",
                "--pay-type", "salary",
                "--rate", "95000",
                "--current", "false",
                "--start-date", "01-15-2020",
                "--end-date", "01-15-2022",
                "--description", "Widgets"
        ), null);
        assertNotNull(created);

        String listOutput = (String) command.execute(List.of(
                "list",
                "--person-id", person.id()
        ), null);
        assertTrue(listOutput.contains("Acme"));

        String countOutput = (String) command.execute(List.of("count"), null);
        assertEquals("1", countOutput);

        String getOutput = (String) command.execute(List.of(
                "get",
                "--person-id", person.id(),
                "--id", ((com.people.domain.Employment) created).id()
        ), null);
        assertTrue(getOutput.contains("Engineer"));

        Object updated = command.execute(List.of(
                "update",
                "--person-id", person.id(),
                "--id", ((com.people.domain.Employment) created).id(),
                "--name", "Acme",
                "--address", "1 Main St",
                "--job-title", "Senior Engineer",
                "--pay-type", "salary",
                "--rate", "105000",
                "--current", "true",
                "--start-date", "01-15-2020",
                "--description", "Widgets"
        ), null);
        assertNotNull(updated);

        Object deleted = command.execute(List.of(
                "delete",
                "--person-id", person.id(),
                "--id", ((com.people.domain.Employment) created).id()
        ), null);
        assertNotNull(deleted);

        String emptyList = (String) command.execute(List.of(
                "list",
                "--person-id", person.id()
        ), null);
        assertEquals("No employment records found.", emptyList);
    }

    @Test
    void employmentCommandHelpAndUnknownAction() {
        PeopleApi api = PeopleService.createInMemory();
        EmploymentCommand command = new EmploymentCommand(api);

        String usage = (String) command.execute(List.of("help"), null);
        assertTrue(usage.contains("employment create"));

        assertThrows(IllegalArgumentException.class, () -> command.execute(List.of("bogus"), null));
    }

    @Test
    void relationshipCommandCrudAndList() {
        PeopleApi api = PeopleService.createInMemory();
        RelationshipCommand command = new RelationshipCommand(api);
        Person person1 = api.createPerson(samplePerson(null));
        Person person2 = api.createPerson(samplePerson("Byron", LocalDate.of(1816, 1, 1)));

        Relationship created = (Relationship) command.execute(List.of(
                "create",
                "--person-id", person1.id(),
                "--related-person-id", person2.id(),
                "--type", "cousin"
        ), null);
        assertNotNull(created.id());

        String listOutput = (String) command.execute(List.of(
                "list",
                "--person-id", person1.id()
        ), null);
        assertTrue(listOutput.contains(created.id()));

        String countOutput = (String) command.execute(List.of("count"), null);
        assertEquals("1", countOutput);

        String getOutput = (String) command.execute(List.of(
                "get",
                "--person-id", person1.id(),
                "--id", created.id()
        ), null);
        assertTrue(getOutput.contains("COUSIN"));

        Relationship updated = (Relationship) command.execute(List.of(
                "update",
                "--person-id", person1.id(),
                "--id", created.id(),
                "--related-person-id", person2.id(),
                "--type", "grandparent"
        ), null);
        assertEquals("GRANDPARENT", updated.type().name());

        Relationship deleted = (Relationship) command.execute(List.of(
                "delete",
                "--person-id", person1.id(),
                "--id", created.id()
        ), null);
        assertEquals(created.id(), deleted.id());

        String emptyList = (String) command.execute(List.of(
                "list",
                "--person-id", person1.id()
        ), null);
        assertEquals("No relationships found.", emptyList);
    }

    @Test
    void relationshipCommandHelpAndUnknownAction() {
        PeopleApi api = PeopleService.createInMemory();
        RelationshipCommand command = new RelationshipCommand(api);

        String usage = (String) command.execute(List.of(), null);
        assertTrue(usage.contains("relationship create"));

        assertThrows(IllegalArgumentException.class, () -> command.execute(List.of("bogus"), null));
    }

    @Test
    void companyCommandList() {
        PeopleApi api = PeopleService.createInMemory();
        CompanyCommand command = new CompanyCommand(api);

        String emptyList = (String) command.execute(List.of("list"), null);
        assertEquals("No companies found.", emptyList);

        Person person1 = api.createPerson(samplePerson(null));
        Person person2 = api.createPerson(samplePerson("Byron", LocalDate.of(1816, 1, 1)));
        api.createEmployment(new com.people.domain.Employment(null, person1.id(), "Acme",
                "Widgets", "1 Main St", "Engineer", com.people.domain.PayType.SALARY,
                BigDecimal.valueOf(90000), true, LocalDate.of(2021, 1, 1), null));
        api.createEmployment(new com.people.domain.Employment(null, person2.id(), "Acme",
                "Widgets", "1 Main St", "Analyst", com.people.domain.PayType.SALARY,
                BigDecimal.valueOf(85000), true, LocalDate.of(2022, 1, 1), null));

        String listOutput = (String) command.execute(List.of("list"), null);
        assertTrue(listOutput.contains("Acme"));
        assertTrue(listOutput.contains("2"));

        String countOutput = (String) command.execute(List.of("count"), null);
        assertEquals("1", countOutput);
    }

    @Test
    void companyCommandHelpAndUnknownAction() {
        PeopleApi api = PeopleService.createInMemory();
        CompanyCommand command = new CompanyCommand(api);

        String usage = (String) command.execute(List.of("help"), null);
        assertTrue(usage.contains("company list"));

        assertThrows(IllegalArgumentException.class, () -> command.execute(List.of("bogus"), null));
        assertThrows(IllegalArgumentException.class, () -> command.execute(List.of("list", "extra"), null));
    }

    @Test
    void personCommandCrudListAndPicture() throws Exception {
        PeopleApi api = PeopleService.createInMemory();
        PersonCommand command = new PersonCommand(api);

        Person created = (Person) command.execute(List.of(
                "create",
                "--first", "Ada",
                "--last", "Lovelace",
                "--dob", "12-10-1815",
                "--gender", "female",
                "--preferred-gender", "female"
        ), null);
        assertNotNull(created.id());

        String countOutput = (String) command.execute(List.of("count"), null);
        assertEquals("1", countOutput);

        String listOutput = (String) command.execute(List.of("list"), null);
        assertTrue(listOutput.contains("Lovelace"));

        String getOutput = (String) command.execute(List.of(
                "get",
                "--id", created.id()
        ), null);
        assertTrue(getOutput.contains("First: Ada"));

        Person updated = (Person) command.execute(List.of(
                "update",
                "--id", created.id(),
                "--first", "Ada",
                "--middle", "M.",
                "--last", "Byron",
                "--dob", "12-10-1815",
                "--gender", "female",
                "--preferred-gender", "female"
        ), null);
        assertEquals("Byron", updated.lastName());

        Path temp = Files.createTempFile("people-picture", ".jpg");
        Person pictureUpdated = (Person) command.execute(List.of(
                "picture",
                "--id", created.id(),
                "--file", temp.toString()
        ), null);
        assertEquals(temp.toString(), pictureUpdated.picturePath());

        Person deleted = (Person) command.execute(List.of(
                "delete",
                "--id", created.id()
        ), null);
        assertEquals(created.id(), deleted.id());
    }

    @Test
    void personCommandHelpAndUnknownAction() {
        PeopleApi api = PeopleService.createInMemory();
        PersonCommand command = new PersonCommand(api);

        String usage = (String) command.execute(List.of("help"), null);
        assertTrue(usage.contains("person create"));

        assertThrows(IllegalArgumentException.class, () -> command.execute(List.of("bogus"), null));
    }

    @Test
    void personCommandValidationAndFormattingEdges() throws Exception {
        PeopleApi api = PeopleService.createInMemory();
        PersonCommand command = new PersonCommand(api);

        String emptyList = (String) command.execute(List.of("list"), null);
        assertEquals("No people found.", emptyList);

        assertThrows(IllegalArgumentException.class, () -> command.execute(List.of(
                "create",
                "--id", "p1",
                "--first", "Ada",
                "--last", "Lovelace",
                "--dob", "12-10-1815",
                "--gender", "female",
                "--preferred-gender", "female"
        ), null));

        assertThrows(IllegalArgumentException.class, () -> command.execute(List.of(
                "create",
                "--first", "Ada",
                "--last", "Lovelace",
                "--dob", "12-10-1815",
                "--gender", "female",
                "--preferred-gender", "other"
        ), null));

        Person person = (Person) command.execute(List.of(
                "create",
                "--first", "Ada",
                "--middle", "M.",
                "--last", "Lovelace",
                "--dob", "12-10-1815",
                "--gender", "female",
                "--preferred-gender", "other",
                "--preferred-gender-other", "other-label"
        ), null);

        assertThrows(IllegalArgumentException.class, () -> command.execute(List.of(
                "update",
                "--id", person.id(),
                "--first", "Ada",
                "--last", "Lovelace",
                "--dob", "12-10-1815",
                "--gender", "female",
                "--preferred-gender", "female",
                "--picture", "x.jpg"
        ), null));

        assertThrows(IllegalArgumentException.class, () -> command.execute(List.of(
                "picture",
                "--id", person.id(),
                "--file", "photo.gif"
        ), null));

        assertThrows(IllegalArgumentException.class, () -> command.execute(List.of(
                "picture",
                "--id", person.id(),
                "--file", "missing.jpg"
        ), null));

        Path temp = Files.createTempFile("people-picture", ".jpeg");
        command.execute(List.of(
                "picture",
                "--id", person.id(),
                "--file", temp.toString()
        ), null);

        AddressCommand addressCommand = new AddressCommand(api);
        addressCommand.execute(List.of(
                "create",
                "--person-id", person.id(),
                "--street", "123 Main St",
                "--town", "Boston",
                "--state", "MA",
                "--zip", "02110",
                "--type", "house",
                "--owns", "true",
                "--primary", "true",
                "--monthly-payment", "0",
                "--bedrooms", "3",
                "--bathrooms", "2"
        ), null);
        addressCommand.execute(List.of(
                "create",
                "--person-id", person.id(),
                "--street", "456 Pine St",
                "--town", "Boston",
                "--state", "MA",
                "--zip", "02111",
                "--type", "apartment",
                "--owns", "false",
                "--primary", "false",
                "--monthly-payment", "1200",
                "--bedrooms", "2",
                "--bathrooms", "1"
        ), null);

        EmploymentCommand employmentCommand = new EmploymentCommand(api);
        employmentCommand.execute(List.of(
                "create",
                "--person-id", person.id(),
                "--name", "Acme",
                "--address", "1 Main St",
                "--job-title", "Engineer",
                "--pay-type", "salary",
                "--rate", "90000",
                "--current", "true",
                "--start-date", "01-01-2020"
        ), null);
        employmentCommand.execute(List.of(
                "create",
                "--person-id", person.id(),
                "--name", "Beta",
                "--address", "2 Main St",
                "--job-title", "Analyst",
                "--pay-type", "hourly",
                "--rate", "40",
                "--current", "false",
                "--start-date", "01-01-2018",
                "--end-date", "01-01-2019"
        ), null);

        RelationshipCommand relationshipCommand = new RelationshipCommand(api);
        Person other = (Person) command.execute(List.of(
                "create",
                "--first", "Grace",
                "--last", "Hopper",
                "--dob", "12-09-1906",
                "--gender", "female",
                "--preferred-gender", "female"
        ), null);
        relationshipCommand.execute(List.of(
                "create",
                "--person-id", person.id(),
                "--related-person-id", other.id(),
                "--type", "cousin"
        ), null);

        String personDetails = (String) command.execute(List.of(
                "get",
                "--id", person.id()
        ), null);
        assertTrue(personDetails.contains("Addresses:"));
        assertTrue(personDetails.contains("Employment:"));
    }

    @Test
    void dataCommandExportImportAndHelp() throws Exception {
        PeopleApi api = PeopleService.createInMemory();
        Person person1 = api.createPerson(samplePerson(null));
        Person person2 = api.createPerson(samplePerson("Byron", LocalDate.of(1816, 1, 1)));
        api.createAddress(new Address(null, person1.id(), "123 Main St", "Boston", "MA", "02110",
                AddressType.HOUSE, "Primary", true, true, BigDecimal.ZERO, 3, 2));
        api.createEmployment(new Employment(null, person1.id(), "Acme", "Widgets", "1 Main St", "Engineer",
                PayType.SALARY, BigDecimal.valueOf(90000), true, LocalDate.of(2021, 1, 1), null));
        api.createRelationship(new Relationship(null, person1.id(), person2.id(), RelationshipType.COUSIN));

        DataCommand exportCommand = new DataCommand(api);
        Path temp = Files.createTempFile("people-export", ".json");
        String exportMessage = (String) exportCommand.execute(List.of(
                "export",
                "--file", temp.toString()
        ), null);
        assertTrue(exportMessage.contains("Exported 2 people"));

        PeopleApi importApi = PeopleService.createInMemory();
        DataCommand importCommand = new DataCommand(importApi);
        String importMessage = (String) importCommand.execute(List.of(
                "import",
                "--file", temp.toString()
        ), null);
        assertTrue(importMessage.contains("Imported"), () -> "importMessage=" + importMessage);
        assertEquals(2, importApi.listPeople().size());
        assertEquals(1, importApi.listAddressesFiltered(null, null, null, null).size());
        assertEquals(1, importApi.listAllEmployments().size());
        assertEquals(1, totalRelationships(importApi));

        importCommand.execute(List.of("import", "--file", temp.toString()), null);
        assertEquals(2, importApi.listPeople().size());
        assertEquals(1, importApi.listAddressesFiltered(null, null, null, null).size());

        String usage = (String) exportCommand.execute(List.of("help"), null);
        assertTrue(usage.contains("data export"));
        assertThrows(IllegalArgumentException.class, () -> exportCommand.execute(List.of("bogus"), null));
    }

    private Person samplePerson(String id) {
        return new Person(id, "Ada", null, "Lovelace", LocalDate.of(1815, 12, 10),
                Gender.FEMALE, PreferredGender.of(PreferredGenderType.FEMALE), null);
    }

    private Person samplePerson(String lastName, LocalDate dob) {
        return new Person(null, "Ada", null, lastName, dob,
                Gender.FEMALE, PreferredGender.of(PreferredGenderType.FEMALE), null);
    }

    private int totalRelationships(PeopleApi api) {
        int total = 0;
        for (Person person : api.listPeople()) {
            total += api.listRelationships(person.id()).size();
        }
        return total;
    }
}
