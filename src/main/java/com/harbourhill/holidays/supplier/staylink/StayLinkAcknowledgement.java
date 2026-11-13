package com.harbourhill.holidays.supplier.staylink;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class StayLinkAcknowledgement {

    private String requestId;
    private String state;
}
