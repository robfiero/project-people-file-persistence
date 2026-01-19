package com.people.cli.data;

import java.util.List;

public record DataSnapshot(
        List<PersonData> people,
        List<AddressData> addresses,
        List<EmploymentData> employments,
        List<RelationshipData> relationships
) {
    public record PersonData(
            String id,
            String firstName,
            String middleName,
            String lastName,
            String dateOfBirth,
            String gender,
            String preferredGenderType,
            String preferredGenderOther,
            String picturePath
    ) {
    }

    public record AddressData(
            String id,
            String personId,
            String address,
            String town,
            String state,
            String zip,
            String type,
            String description,
            boolean owns,
            boolean primary,
            String monthlyPayment,
            int bedrooms,
            int bathrooms
    ) {
    }

    public record EmploymentData(
            String id,
            String personId,
            String name,
            String description,
            String address,
            String jobTitle,
            String payType,
            String rateOfPay,
            boolean currentEmployer,
            String startDate,
            String endDate
    ) {
    }

    public record RelationshipData(
            String id,
            String personId,
            String relatedPersonId,
            String type
    ) {
    }
}
