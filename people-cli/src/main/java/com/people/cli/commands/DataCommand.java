package com.people.cli.commands;

import cli.Command;
import cli.CommandContext;
import com.people.api.PeopleApi;
import com.people.cli.CliArgs;
import com.people.cli.data.DataJson;
import com.people.cli.data.DataSnapshot;
import com.people.cli.data.DataSnapshot.AddressData;
import com.people.cli.data.DataSnapshot.EmploymentData;
import com.people.cli.data.DataSnapshot.PersonData;
import com.people.cli.data.DataSnapshot.RelationshipData;
import com.people.domain.Address;
import com.people.domain.AddressType;
import com.people.domain.Employment;
import com.people.domain.Gender;
import com.people.domain.PayType;
import com.people.domain.Person;
import com.people.domain.PreferredGender;
import com.people.domain.PreferredGenderType;
import com.people.domain.Relationship;
import com.people.domain.RelationshipType;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class DataCommand implements Command {
    private final PeopleApi api;

    public DataCommand(PeopleApi api) {
        this.api = api;
    }

    @Override
    public String name() {
        return "data";
    }

    @Override
    public String description() {
        return "Import/export data (type: data help for parameters)";
    }

    @Override
    public Object execute(List<String> args, CommandContext ctx) {
        if (args.isEmpty() || "help".equalsIgnoreCase(args.get(0))) {
            return usage();
        }
        String action = args.get(0).toLowerCase();
        return switch (action) {
            case "export" -> exportData(args.subList(1, args.size()));
            case "import" -> importData(args.subList(1, args.size()));
            default -> throw new IllegalArgumentException("Unknown action: " + action);
        };
    }

    private String usage() {
        return """
                data export --file <path:.json>
                data import --file <path:.json>
                """;
    }

    private String exportData(List<String> args) {
        Map<String, String> map = CliArgs.parse(args);
        String file = CliArgs.require(map, "file");
        DataSnapshot snapshot = snapshotFromApi();
        String json = DataJson.write(snapshot);
        writeFile(file, json);
        return String.format("Exported %d people, %d addresses, %d employments, %d relationships to %s",
                snapshot.people().size(),
                snapshot.addresses().size(),
                snapshot.employments().size(),
                snapshot.relationships().size(),
                file);
    }

    private String importData(List<String> args) {
        Map<String, String> map = CliArgs.parse(args);
        String file = CliArgs.require(map, "file");
        String json = readFile(file);
        DataSnapshot snapshot = DataJson.read(json);
        ImportResult result = importSnapshot(snapshot);
        return String.format(
                "Imported %d people (%d skipped), %d addresses (%d skipped), %d employments, %d relationships",
                result.peopleCreated,
                result.peopleSkipped,
                result.addressesCreated,
                result.addressesSkipped,
                result.employmentsCreated,
                result.relationshipsCreated
        );
    }

    private DataSnapshot snapshotFromApi() {
        List<PersonData> people = new ArrayList<>();
        for (Person person : api.listPeople()) {
            String preferredOther = person.preferredGender().otherLabel();
            people.add(new PersonData(
                    person.id(),
                    person.firstName(),
                    person.middleName(),
                    person.lastName(),
                    person.dateOfBirth().toString(),
                    person.gender().name(),
                    person.preferredGender().type().name(),
                    preferredOther,
                    person.picturePath()
            ));
        }
        List<AddressData> addresses = new ArrayList<>();
        for (Address address : api.listAddressesFiltered(null, null, null, null)) {
            addresses.add(new AddressData(
                    address.id(),
                    address.personId(),
                    address.address(),
                    address.town(),
                    address.state(),
                    address.zip(),
                    address.type().name(),
                    address.description(),
                    address.owns(),
                    address.primary(),
                    address.monthlyPayment().toPlainString(),
                    address.bedrooms(),
                    address.bathrooms()
            ));
        }
        List<EmploymentData> employments = new ArrayList<>();
        for (Employment employment : api.listAllEmployments()) {
            employments.add(new EmploymentData(
                    employment.id(),
                    employment.personId(),
                    employment.name(),
                    employment.description(),
                    employment.address(),
                    employment.jobTitle(),
                    employment.payType().name(),
                    employment.rateOfPay().toPlainString(),
                    employment.currentEmployer(),
                    employment.startDate().toString(),
                    employment.endDate() == null ? null : employment.endDate().toString()
            ));
        }
        List<RelationshipData> relationships = new ArrayList<>();
        for (Person person : api.listPeople()) {
            for (Relationship relationship : api.listRelationships(person.id())) {
                relationships.add(new RelationshipData(
                        relationship.id(),
                        relationship.personId(),
                        relationship.relatedPersonId(),
                        relationship.type().name()
                ));
            }
        }
        return new DataSnapshot(people, addresses, employments, relationships);
    }

    private ImportResult importSnapshot(DataSnapshot snapshot) {
        Map<String, String> personIdMap = new HashMap<>();
        Map<String, Person> existingPeople = new HashMap<>();
        for (Person person : api.listPeople()) {
            existingPeople.put(personKey(person.firstName(), person.lastName(), person.gender(), person.dateOfBirth()),
                    person);
        }
        ImportResult result = new ImportResult();
        for (PersonData person : snapshot.people()) {
            String key = personKey(person.firstName(), person.lastName(),
                    Gender.valueOf(person.gender()), LocalDate.parse(person.dateOfBirth()));
            Person existing = existingPeople.get(key);
            if (existing != null) {
                personIdMap.put(person.id(), existing.id());
                result.peopleSkipped++;
                continue;
            }
            PreferredGender preferredGender = parsePreferredGender(person.preferredGenderType(),
                    person.preferredGenderOther());
            Person created = api.createPerson(new Person(
                    null,
                    person.firstName(),
                    person.middleName(),
                    person.lastName(),
                    LocalDate.parse(person.dateOfBirth()),
                    Gender.valueOf(person.gender()),
                    preferredGender,
                    person.picturePath()
            ));
            existingPeople.put(key, created);
            personIdMap.put(person.id(), created.id());
            result.peopleCreated++;
        }

        Set<String> addressKeys = new HashSet<>();
        for (Address address : api.listAddressesFiltered(null, null, null, null)) {
            addressKeys.add(addressKey(address.address(), address.town(), address.state(), address.zip()));
        }

        for (AddressData address : snapshot.addresses()) {
            String personId = personIdMap.get(address.personId());
            if (personId == null) {
                continue;
            }
            String key = addressKey(address.address(), address.town(), address.state(), address.zip());
            if (addressKeys.contains(key)) {
                result.addressesSkipped++;
                continue;
            }
            api.createAddress(new Address(
                    null,
                    personId,
                    address.address(),
                    address.town(),
                    address.state(),
                    address.zip(),
                    AddressType.valueOf(address.type()),
                    address.description(),
                    address.owns(),
                    address.primary(),
                    new BigDecimal(address.monthlyPayment()),
                    address.bedrooms(),
                    address.bathrooms()
            ));
            addressKeys.add(key);
            result.addressesCreated++;
        }

        for (EmploymentData employment : snapshot.employments()) {
            String personId = personIdMap.get(employment.personId());
            if (personId == null) {
                continue;
            }
            api.createEmployment(new Employment(
                    null,
                    personId,
                    employment.name(),
                    employment.description(),
                    employment.address(),
                    employment.jobTitle(),
                    PayType.valueOf(employment.payType()),
                    new BigDecimal(employment.rateOfPay()),
                    employment.currentEmployer(),
                    LocalDate.parse(employment.startDate()),
                    employment.endDate() == null ? null : LocalDate.parse(employment.endDate())
            ));
            result.employmentsCreated++;
        }

        for (RelationshipData relationship : snapshot.relationships()) {
            String personId = personIdMap.get(relationship.personId());
            String relatedId = personIdMap.get(relationship.relatedPersonId());
            if (personId == null || relatedId == null) {
                continue;
            }
            if (personId.equals(relatedId)) {
                continue;
            }
            api.createRelationship(new Relationship(
                    null,
                    personId,
                    relatedId,
                    RelationshipType.valueOf(relationship.type())
            ));
            result.relationshipsCreated++;
        }

        return result;
    }

    private PreferredGender parsePreferredGender(String typeValue, String otherLabel) {
        PreferredGenderType type = PreferredGenderType.valueOf(typeValue);
        if (type == PreferredGenderType.OTHER) {
            return PreferredGender.other(otherLabel == null ? "other" : otherLabel);
        }
        return PreferredGender.of(type);
    }

    private String personKey(String firstName, String lastName, Gender gender, LocalDate dob) {
        return normalize(firstName) + "|" + normalize(lastName) + "|" + gender.name() + "|" + dob;
    }

    private String addressKey(String address, String town, String state, String zip) {
        return normalize(address) + "|" + normalize(town) + "|" + normalize(state) + "|" + normalize(zip);
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase();
    }

    private String readFile(String file) {
        try {
            return Files.readString(Path.of(file));
        } catch (Exception ex) {
            throw new IllegalArgumentException("Failed to read file: " + file, ex);
        }
    }

    private void writeFile(String file, String content) {
        try {
            Files.writeString(Path.of(file), content);
        } catch (Exception ex) {
            throw new IllegalArgumentException("Failed to write file: " + file, ex);
        }
    }

    private static final class ImportResult {
        private int peopleCreated;
        private int peopleSkipped;
        private int addressesCreated;
        private int addressesSkipped;
        private int employmentsCreated;
        private int relationshipsCreated;
    }
}
