package com.rent.rentsite.converter;

import com.rent.rentsite.entity.enums.RequestStatus;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class RequestStatusConverter
    implements AttributeConverter<RequestStatus, String>
{

    @Override
    public String convertToDatabaseColumn(RequestStatus attribute) {
        if (attribute == null) {
            return null;
        }
        return switch (attribute) {
            case new_ -> "new";
            case pending -> "pending";
            case done -> "done";
            case rejected -> "rejected";
        };
    }

    @Override
    public RequestStatus convertToEntityAttribute(String dbData) {
        if (dbData == null) {
            return null;
        }
        return switch (dbData) {
            case "new" -> RequestStatus.new_;
            case "pending" -> RequestStatus.pending;
            case "done" -> RequestStatus.done;
            case "rejected" -> RequestStatus.rejected;
            default -> throw new IllegalArgumentException(
                "Unknown request status: " + dbData
            );
        };
    }
}
