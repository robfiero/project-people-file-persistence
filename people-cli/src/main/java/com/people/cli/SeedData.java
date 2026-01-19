package com.people.cli;

import com.people.api.PeopleApi;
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
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public final class SeedData {
    private SeedData() {
    }

    public static void populate(PeopleApi api) {
        int peopleCount = 1000;
        int relationshipsPerPerson = 10;
        Random random = new Random(42);
        List<Person> people = new ArrayList<>();
        String[] firstNames = {
                "Ada", "Grace", "Alan", "Katherine", "Edsger",
                "Barbara", "Donald", "Margaret", "Tim", "Linus",
                "Claude", "Jean", "Hedy", "Niklaus", "Dorothy",
                "Ken", "Anita", "Evelyn", "Dennis", "Radia",
                "James", "Mary", "Patricia", "Jennifer", "Michael",
                "Linda", "Elizabeth", "William", "David", "Susan"
        };
        String[] lastNames = {
                "Lovelace", "Hopper", "Turing", "Johnson", "Dijkstra",
                "Liskov", "Knuth", "Hamilton", "BernersLee", "Torvalds",
                "Shannon", "Bartik", "Lamarr", "Wirth", "Vaughan",
                "Thompson", "Borg", "Boyd", "Ritchie", "Perlman",
                "Gosling", "Smith", "Brown", "Davis", "Miller",
                "Wilson", "Moore", "Taylor", "Anderson", "Thomas"
        };
        Map<String, String[]> citiesByState = buildCitiesByState();
        String[] streetNames = {
                "Maple", "Oak", "Pine", "Cedar", "Elm", "Walnut", "Cherry",
                "Birch", "Ash", "Willow", "Chestnut", "Spruce", "Hickory",
                "Poplar", "Magnolia", "Park", "Lake", "Hill", "Ridge", "Valley",
                "River", "Forest", "Highland", "Meadow", "Sycamore", "Sunset",
                "Washington", "Jefferson", "Adams", "Lincoln", "Madison",
                "Jackson", "Franklin", "Roosevelt", "Grant", "Harrison",
                "Church", "Main", "Broad", "Center", "Market", "High"
        };
        String[] streetSuffixes = {
                "St", "Ave", "Blvd", "Rd", "Dr", "Ln", "Ct", "Pl", "Way", "Terrace"
        };
        String[] unitTypes = {"Apt", "Unit", "Suite", "#"};
        String[] stateCodes = {
                "AL", "AK", "AZ", "AR", "CA", "CO", "CT", "DE", "FL", "GA",
                "HI", "ID", "IL", "IN", "IA", "KS", "KY", "LA", "ME", "MD",
                "MA", "MI", "MN", "MS", "MO", "MT", "NE", "NV", "NH", "NJ",
                "NM", "NY", "NC", "ND", "OH", "OK", "OR", "PA", "RI", "SC",
                "SD", "TN", "TX", "UT", "VT", "VA", "WA", "WV", "WI", "WY"
        };
        int[] stateWeights = {
                5039, 732, 7274, 3040, 39518, 5774, 3606, 989, 21538, 10712,
                1455, 1839, 12812, 6786, 3190, 2937, 4506, 4658, 1362, 6177,
                7029, 10083, 5706, 2961, 6155, 1085, 1961, 3105, 1378, 9289,
                2118, 20215, 10439, 779, 11799, 3957, 4237, 13003, 1097, 5147,
                887, 6911, 29145, 3272, 645, 8631, 7705, 1783, 5894, 579
        };
        List<String> personStates = new ArrayList<>(peopleCount);
        personStates.addAll(Arrays.asList(stateCodes));
        while (personStates.size() < peopleCount) {
            personStates.add(weightedState(stateCodes, stateWeights, random));
        }
        Collections.shuffle(personStates, random);

        for (int i = 0; i < peopleCount; i++) {
            Gender gender = (i % 3 == 0) ? Gender.NON_BINARY : (i % 2 == 0 ? Gender.MALE : Gender.FEMALE);
            PreferredGender preferredGender = PreferredGender.of(PreferredGenderType.values()[i % 3]);
            if (i % 7 == 0) {
                preferredGender = PreferredGender.other("other-" + (i + 1));
            }
            LocalDate dob = LocalDate.of(1950 + random.nextInt(50),
                    random.nextInt(12) + 1,
                    random.nextInt(28) + 1);
            String firstName = firstNames[random.nextInt(firstNames.length)];
            String lastName = lastNames[random.nextInt(lastNames.length)];
            Person created = api.createPerson(new Person(null, firstName, null, lastName, dob, gender,
                    preferredGender, null));
            people.add(created);

            for (int a = 0; a < 3; a++) {
                AddressType type = AddressType.values()[a % AddressType.values().length];
                boolean owns = a == 0;
                boolean primary = a == 0;
                BigDecimal monthly = owns ? BigDecimal.ZERO : BigDecimal.valueOf(1200 + (a * 250));
                String state = personStates.get(i);
                String town = pickCityForState(citiesByState, state, random);
                String street = randomStreetAddress(random, streetNames, streetSuffixes, unitTypes, owns);
                String zip = randomZip(random);
                int bedrooms = 1 + random.nextInt(4);
                int bathrooms = 1 + random.nextInt(3);
                String description = primary ? "Primary residence for " + created.firstName()
                        : (owns ? "Secondary residence for " + created.firstName()
                        : "Rental residence for " + created.firstName());
                Address address = new Address(null, created.id(),
                        street,
                        town,
                        state,
                        zip,
                        type,
                        description,
                        owns,
                        primary,
                        monthly,
                        bedrooms,
                        bathrooms);
                api.createAddress(address);
            }

            for (int e = 0; e < 2; e++) {
                PayType payType = (e % 2 == 0) ? PayType.SALARY : PayType.HOURLY;
                BigDecimal rate = (payType == PayType.SALARY)
                        ? BigDecimal.valueOf(75000 + (i * 1000L))
                        : BigDecimal.valueOf(40 + i);
                boolean currentEmployer = e == 0;
                LocalDate startDate = LocalDate.of(2010 + (i % 10), (e + 3), (i % 28) + 1);
                LocalDate endDate = currentEmployer ? null : startDate.plusYears(3);
                Employment employment = new Employment(null, created.id(),
                        "Company " + (e + 1) + " for " + created.firstName(),
                        "Example employer " + (e + 1),
                        (200 + i) + " Business Rd",
                        e == 0 ? "Engineer" : "Analyst",
                        payType,
                        rate,
                        currentEmployer,
                        startDate,
                        endDate);
                api.createEmployment(employment);
            }
        }

        RelationshipType[] types = {
                RelationshipType.SPOUSE,
                RelationshipType.CHILD,
                RelationshipType.AUNT,
                RelationshipType.UNCLE,
                RelationshipType.NIECE,
                RelationshipType.NEPHEW,
                RelationshipType.COUSIN
        };
        for (Person source : people) {
            for (int r = 0; r < relationshipsPerPerson; r++) {
                Person target = people.get(random.nextInt(people.size()));
                while (target.id().equals(source.id())) {
                    target = people.get(random.nextInt(people.size()));
                }
                RelationshipType type = types[random.nextInt(types.length)];
                Relationship relationship = new Relationship(null, source.id(), target.id(), type);
                api.createRelationship(relationship);
            }
        }
    }

    private static String weightedState(String[] states, int[] weights, Random random) {
        int total = 0;
        for (int weight : weights) {
            total += weight;
        }
        int pick = random.nextInt(total);
        int running = 0;
        for (int i = 0; i < states.length; i++) {
            running += weights[i];
            if (pick < running) {
                return states[i];
            }
        }
        return states[states.length - 1];
    }

    private static String randomStreetAddress(Random random,
                                              String[] streetNames,
                                              String[] streetSuffixes,
                                              String[] unitTypes,
                                              boolean owns) {
        int number = 100 + random.nextInt(9900);
        String streetName = streetNames[random.nextInt(streetNames.length)];
        String suffix = streetSuffixes[random.nextInt(streetSuffixes.length)];
        String address = number + " " + streetName + " " + suffix;
        if (!owns && random.nextBoolean()) {
            String unitType = unitTypes[random.nextInt(unitTypes.length)];
            int unitNumber = 1 + random.nextInt(50);
            address = address + " " + unitType + " " + unitNumber;
        }
        return address;
    }

    private static String randomZip(Random random) {
        int zip = 10000 + random.nextInt(90000);
        return String.valueOf(zip);
    }

    private static Map<String, String[]> buildCitiesByState() {
        Map<String, String[]> cities = new HashMap<>();
        cities.put("AL", new String[]{"Birmingham", "Montgomery", "Mobile"});
        cities.put("AK", new String[]{"Anchorage", "Juneau", "Fairbanks"});
        cities.put("AZ", new String[]{"Phoenix", "Tucson", "Mesa"});
        cities.put("AR", new String[]{"Little Rock", "Fayetteville", "Fort Smith"});
        cities.put("CA", new String[]{"Los Angeles", "San Diego", "San Jose"});
        cities.put("CO", new String[]{"Denver", "Colorado Springs", "Aurora"});
        cities.put("CT", new String[]{"Bridgeport", "New Haven", "Stamford"});
        cities.put("DE", new String[]{"Wilmington", "Dover", "Newark"});
        cities.put("FL", new String[]{"Jacksonville", "Miami", "Tampa"});
        cities.put("GA", new String[]{"Atlanta", "Augusta", "Savannah"});
        cities.put("HI", new String[]{"Honolulu", "Hilo", "Kailua"});
        cities.put("ID", new String[]{"Boise", "Meridian", "Nampa"});
        cities.put("IL", new String[]{"Chicago", "Aurora", "Naperville"});
        cities.put("IN", new String[]{"Indianapolis", "Fort Wayne", "Evansville"});
        cities.put("IA", new String[]{"Des Moines", "Cedar Rapids", "Davenport"});
        cities.put("KS", new String[]{"Wichita", "Overland Park", "Kansas City"});
        cities.put("KY", new String[]{"Louisville", "Lexington", "Bowling Green"});
        cities.put("LA", new String[]{"New Orleans", "Baton Rouge", "Shreveport"});
        cities.put("ME", new String[]{"Portland", "Lewiston", "Bangor"});
        cities.put("MD", new String[]{"Baltimore", "Frederick", "Rockville"});
        cities.put("MA", new String[]{"Boston", "Worcester", "Springfield"});
        cities.put("MI", new String[]{"Detroit", "Grand Rapids", "Lansing"});
        cities.put("MN", new String[]{"Minneapolis", "Saint Paul", "Rochester"});
        cities.put("MS", new String[]{"Jackson", "Gulfport", "Southaven"});
        cities.put("MO", new String[]{"Kansas City", "Saint Louis", "Springfield"});
        cities.put("MT", new String[]{"Billings", "Missoula", "Bozeman"});
        cities.put("NE", new String[]{"Omaha", "Lincoln", "Bellevue"});
        cities.put("NV", new String[]{"Las Vegas", "Henderson", "Reno"});
        cities.put("NH", new String[]{"Manchester", "Nashua", "Concord"});
        cities.put("NJ", new String[]{"Newark", "Jersey City", "Paterson"});
        cities.put("NM", new String[]{"Albuquerque", "Las Cruces", "Santa Fe"});
        cities.put("NY", new String[]{"New York", "Buffalo", "Rochester"});
        cities.put("NC", new String[]{"Charlotte", "Raleigh", "Greensboro"});
        cities.put("ND", new String[]{"Fargo", "Bismarck", "Grand Forks"});
        cities.put("OH", new String[]{"Columbus", "Cleveland", "Cincinnati"});
        cities.put("OK", new String[]{"Oklahoma City", "Tulsa", "Norman"});
        cities.put("OR", new String[]{"Portland", "Eugene", "Salem"});
        cities.put("PA", new String[]{"Philadelphia", "Pittsburgh", "Allentown"});
        cities.put("RI", new String[]{"Providence", "Cranston", "Warwick"});
        cities.put("SC", new String[]{"Columbia", "Charleston", "Greenville"});
        cities.put("SD", new String[]{"Sioux Falls", "Rapid City", "Aberdeen"});
        cities.put("TN", new String[]{"Nashville", "Memphis", "Knoxville"});
        cities.put("TX", new String[]{"Houston", "San Antonio", "Dallas"});
        cities.put("UT", new String[]{"Salt Lake City", "West Valley City", "Provo"});
        cities.put("VT", new String[]{"Burlington", "South Burlington", "Rutland"});
        cities.put("VA", new String[]{"Virginia Beach", "Norfolk", "Richmond"});
        cities.put("WA", new String[]{"Seattle", "Spokane", "Tacoma"});
        cities.put("WV", new String[]{"Charleston", "Huntington", "Morgantown"});
        cities.put("WI", new String[]{"Milwaukee", "Madison", "Green Bay"});
        cities.put("WY", new String[]{"Cheyenne", "Casper", "Laramie"});
        return cities;
    }

    private static String pickCityForState(Map<String, String[]> citiesByState,
                                           String state,
                                           Random random) {
        String[] cities = citiesByState.get(state);
        if (cities == null || cities.length == 0) {
            return "Springfield";
        }
        return cities[random.nextInt(cities.length)];
    }
}
