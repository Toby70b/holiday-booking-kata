package com.harbourhill.holidays.supplier.staylink;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class StayLinkMessage {

    private String messageType;
    private String clientReference;
    private String supplierReference;
    private String requestId;
    private String reason;
    private String timestamp;
}
