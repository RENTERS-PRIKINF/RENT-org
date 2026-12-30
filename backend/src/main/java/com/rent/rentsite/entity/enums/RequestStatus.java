package com.rent.rentsite.entity.enums;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;

public enum RequestStatus {
    @JsonProperty("new")
    @JsonAlias("new_")
    new_,

    pending,
    done,
    rejected,
}
