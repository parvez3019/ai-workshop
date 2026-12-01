package com.olx.ads.domain;

import com.fasterxml.jackson.annotation.JsonProperty;

public enum Category {
    @JsonProperty("cars") CARS,
    @JsonProperty("mobiles") MOBILES,
    @JsonProperty("property") PROPERTY
}
